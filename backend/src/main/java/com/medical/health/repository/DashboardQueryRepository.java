package com.medical.health.repository;

import com.medical.health.dto.dashboard.DailyValueRow;
import com.medical.health.dto.dashboard.LabelCountRow;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Aggregations backing the dashboards.
 *
 * <p>Kept separate from {@link ReportQueryRepository}: reports are period-driven and exported,
 * dashboards are near-real-time and cached, and mixing the two would make either hard to tune.</p>
 */
@Repository
public class DashboardQueryRepository {

    private final EntityManager entityManager;

    public DashboardQueryRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * Appointment count in a window, optionally for one doctor (used by the doctor dashboard).
     */
    public long countAppointments(UUID hospitalId, UUID doctorId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT COUNT(a) FROM Appointment a
                        WHERE a.createdAt >= :from AND a.createdAt < :to
                          AND (:hospitalId IS NULL OR a.doctor.department.hospital.id = :hospitalId)
                          AND (:doctorId IS NULL OR a.doctor.id = :doctorId)
                        """, Long.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("doctorId", doctorId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();
    }

    public long countPatientsRegistered(UUID hospitalId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT COUNT(p) FROM Patient p
                        WHERE p.createdAt >= :from AND p.createdAt < :to
                          AND (:hospitalId IS NULL OR p.hospital.id = :hospitalId)
                        """, Long.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();
    }

    public BigDecimal sumRevenue(UUID hospitalId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT COALESCE(SUM(b.amount), 0) FROM Billing b
                        JOIN Patient p ON p.id = b.patientId
                        WHERE b.createdAt >= :from AND b.createdAt < :to
                          AND (:hospitalId IS NULL OR p.hospital.id = :hospitalId)
                        """, BigDecimal.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();
    }

    public long countOpdEncounters(UUID hospitalId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT COUNT(o) FROM OpdEncounter o
                        WHERE o.createdAt >= :from AND o.createdAt < :to
                          AND (:hospitalId IS NULL OR o.appointment.doctor.department.hospital.id = :hospitalId)
                        """, Long.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();
    }

    /**
     * Currently admitted inpatients. Counts admissions whose status is still ADMITTED rather than
     * filtering on a date, so the figure reflects occupancy now.
     */
    public long countActiveAdmissions(UUID hospitalId) {
        return entityManager.createQuery("""
                        SELECT COUNT(a) FROM IpdAdmission a
                        WHERE UPPER(a.status) = 'ADMITTED'
                          AND (:hospitalId IS NULL OR a.patient.hospital.id = :hospitalId)
                        """, Long.class)
                .setParameter("hospitalId", hospitalId)
                .getSingleResult();
    }

    /**
     * Occupied beds per ward among active admissions.
     */
    public List<LabelCountRow> occupancyByWard(UUID hospitalId) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.dashboard.LabelCountRow(
                                   COALESCE(a.ward, 'UNASSIGNED'), COUNT(a))
                        FROM IpdAdmission a
                        WHERE UPPER(a.status) = 'ADMITTED'
                          AND (:hospitalId IS NULL OR a.patient.hospital.id = :hospitalId)
                        GROUP BY COALESCE(a.ward, 'UNASSIGNED')
                        ORDER BY COUNT(a) DESC
                        """, LabelCountRow.class)
                .setParameter("hospitalId", hospitalId)
                .getResultList();
    }

    /**
     * Lab orders not yet completed.
     */
    public long countPendingLabOrders(UUID hospitalId) {
        return entityManager.createQuery("""
                        SELECT COUNT(l) FROM LabOrder l
                        WHERE (l.status IS NULL OR UPPER(l.status) <> 'COMPLETED')
                          AND (:hospitalId IS NULL OR l.patient.hospital.id = :hospitalId)
                        """, Long.class)
                .setParameter("hospitalId", hospitalId)
                .getSingleResult();
    }

    public List<LabelCountRow> appointmentsByStatus(UUID hospitalId, UUID doctorId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.dashboard.LabelCountRow(a.status, COUNT(a))
                        FROM Appointment a
                        WHERE a.createdAt >= :from AND a.createdAt < :to
                          AND (:hospitalId IS NULL OR a.doctor.department.hospital.id = :hospitalId)
                          AND (:doctorId IS NULL OR a.doctor.id = :doctorId)
                        GROUP BY a.status
                        ORDER BY COUNT(a) DESC
                        """, LabelCountRow.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("doctorId", doctorId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    public List<LabelCountRow> labOrdersByStatus(UUID hospitalId) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.dashboard.LabelCountRow(
                                   COALESCE(l.status, 'UNKNOWN'), COUNT(l))
                        FROM LabOrder l
                        WHERE (:hospitalId IS NULL OR l.patient.hospital.id = :hospitalId)
                        GROUP BY COALESCE(l.status, 'UNKNOWN')
                        ORDER BY COUNT(l) DESC
                        """, LabelCountRow.class)
                .setParameter("hospitalId", hospitalId)
                .getResultList();
    }

    /**
     * Daily revenue for a trend line. Grouping happens in the database via a date cast so only one
     * row per day crosses the wire.
     */
    public List<DailyValueRow> revenueTrend(UUID hospitalId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.dashboard.DailyValueRow(
                                   CAST(b.createdAt AS LocalDate), COALESCE(SUM(b.amount), 0))
                        FROM Billing b
                        JOIN Patient p ON p.id = b.patientId
                        WHERE b.createdAt >= :from AND b.createdAt < :to
                          AND (:hospitalId IS NULL OR p.hospital.id = :hospitalId)
                        GROUP BY CAST(b.createdAt AS LocalDate)
                        ORDER BY CAST(b.createdAt AS LocalDate) ASC
                        """, DailyValueRow.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    /**
     * Daily appointment counts for a trend line.
     */
    public List<DailyValueRow> appointmentTrend(UUID hospitalId, UUID doctorId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.dashboard.DailyValueRow(
                                   CAST(a.createdAt AS LocalDate), COUNT(a))
                        FROM Appointment a
                        WHERE a.createdAt >= :from AND a.createdAt < :to
                          AND (:hospitalId IS NULL OR a.doctor.department.hospital.id = :hospitalId)
                          AND (:doctorId IS NULL OR a.doctor.id = :doctorId)
                        GROUP BY CAST(a.createdAt AS LocalDate)
                        ORDER BY CAST(a.createdAt AS LocalDate) ASC
                        """, DailyValueRow.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("doctorId", doctorId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    /**
     * Busiest doctors by appointment volume.
     *
     * @param limit maximum doctors to return
     */
    public List<LabelCountRow> topDoctors(UUID hospitalId, Instant from, Instant to, int limit) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.dashboard.LabelCountRow(
                                   CONCAT(d.firstName, ' ', d.lastName), COUNT(a))
                        FROM Appointment a
                        JOIN a.doctor d
                        WHERE a.createdAt >= :from AND a.createdAt < :to
                          AND (:hospitalId IS NULL OR d.department.hospital.id = :hospitalId)
                        GROUP BY d.id, d.firstName, d.lastName
                        ORDER BY COUNT(a) DESC
                        """, LabelCountRow.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .setMaxResults(limit)
                .getResultList();
    }

    /**
     * Inventory lines at or below their reorder level, derived from the stock ledger.
     */
    public long countLowStockLines(UUID hospitalId) {
        List<Long> counts = entityManager.createQuery("""
                        SELECT COUNT(e) FROM StockLedgerEntry e
                        JOIN e.item i
                        JOIN e.warehouse w
                        WHERE i.active = TRUE
                          AND (:hospitalId IS NULL OR i.hospital.id = :hospitalId)
                        GROUP BY i.id, w.id, i.reorderLevel
                        HAVING COALESCE(SUM(e.quantityDelta), 0) <= i.reorderLevel
                        """, Long.class)
                .setParameter("hospitalId", hospitalId)
                .getResultList();
        // One row per item/warehouse pair below its level; the dashboard wants how many pairs.
        return counts.size();
    }

    /**
     * Value of medicines currently held, from the pharmacy master.
     */
    public BigDecimal pharmacyStockValue() {
        Double value = entityManager.createQuery("""
                        SELECT COALESCE(SUM(m.stockQuantity * m.price), 0) FROM Medicine m
                        """, Double.class)
                .getSingleResult();
        return BigDecimal.valueOf(value == null ? 0d : value);
    }

    /**
     * @return start of the given day in UTC
     */
    public static Instant startOfDay(LocalDate day) {
        return day.atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
    }
}
