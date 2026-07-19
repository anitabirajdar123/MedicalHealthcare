package com.medical.health.repository;

import com.medical.health.dto.report.DoctorActivityRow;
import com.medical.health.dto.report.InventoryValuationRow;
import com.medical.health.dto.report.LabActivityRow;
import com.medical.health.dto.report.PatientRegistrationRow;
import com.medical.health.dto.report.PharmacyStockRow;
import com.medical.health.dto.report.RevenueRow;
import com.medical.health.dto.report.StatusCountRow;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Read-only aggregations backing the reporting module.
 *
 * <p>Written against the {@link EntityManager} rather than spread across the per-entity Spring
 * Data repositories: these queries span entities (revenue reaches the hospital through the
 * patient) and belong to reporting rather than to any one aggregate.</p>
 */
@Repository
public class ReportQueryRepository {

    private final EntityManager entityManager;

    public ReportQueryRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * Revenue grouped by billing status.
     *
     * <p>{@code Billing} holds a raw {@code patientId} rather than an association, so the hospital
     * filter is applied through an explicit join onto {@code Patient}.</p>
     */
    public List<RevenueRow> revenueByStatus(UUID hospitalId, Instant from, Instant to) {
        TypedQuery<RevenueRow> query = entityManager.createQuery("""
                SELECT new com.medical.health.dto.report.RevenueRow(
                           b.status, COUNT(b), COALESCE(SUM(b.amount), 0))
                FROM Billing b
                JOIN Patient p ON p.id = b.patientId
                WHERE b.createdAt >= :from AND b.createdAt < :to
                  AND (:hospitalId IS NULL OR p.hospital.id = :hospitalId)
                GROUP BY b.status
                ORDER BY b.status ASC
                """, RevenueRow.class);
        return query.setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    /**
     * Patient registrations grouped by gender.
     */
    public List<PatientRegistrationRow> patientRegistrations(UUID hospitalId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.report.PatientRegistrationRow(
                                   COALESCE(p.gender, 'UNSPECIFIED'), COUNT(p))
                        FROM Patient p
                        WHERE p.createdAt >= :from AND p.createdAt < :to
                          AND (:hospitalId IS NULL OR p.hospital.id = :hospitalId)
                        GROUP BY COALESCE(p.gender, 'UNSPECIFIED')
                        ORDER BY COUNT(p) DESC
                        """, PatientRegistrationRow.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    /**
     * Appointment volume per doctor, with the completed subset counted separately.
     */
    public List<DoctorActivityRow> doctorActivity(UUID hospitalId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.report.DoctorActivityRow(
                                   CONCAT(d.firstName, ' ', d.lastName),
                                   COALESCE(d.specialization, 'GENERAL'),
                                   COUNT(a),
                                   SUM(CASE WHEN UPPER(a.status) = 'COMPLETED' THEN 1 ELSE 0 END),
                                   COALESCE(d.consultationFee, 0))
                        FROM Appointment a
                        JOIN a.doctor d
                        WHERE a.createdAt >= :from AND a.createdAt < :to
                          AND (:hospitalId IS NULL OR d.department.hospital.id = :hospitalId)
                        GROUP BY d.id, d.firstName, d.lastName, d.specialization, d.consultationFee
                        ORDER BY COUNT(a) DESC
                        """, DoctorActivityRow.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    /**
     * Appointment counts grouped by status.
     */
    public List<StatusCountRow> appointmentsByStatus(UUID hospitalId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.report.StatusCountRow(a.status, COUNT(a))
                        FROM Appointment a
                        WHERE a.createdAt >= :from AND a.createdAt < :to
                          AND (:hospitalId IS NULL OR a.doctor.department.hospital.id = :hospitalId)
                        GROUP BY a.status
                        ORDER BY COUNT(a) DESC
                        """, StatusCountRow.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    /**
     * Laboratory workload by test and status.
     */
    public List<LabActivityRow> labActivity(UUID hospitalId, Instant from, Instant to) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.report.LabActivityRow(
                                   COALESCE(l.testName, 'UNSPECIFIED'),
                                   COALESCE(l.status, 'UNKNOWN'),
                                   COUNT(l))
                        FROM LabOrder l
                        JOIN l.patient p
                        WHERE l.createdAt >= :from AND l.createdAt < :to
                          AND (:hospitalId IS NULL OR p.hospital.id = :hospitalId)
                        GROUP BY COALESCE(l.testName, 'UNSPECIFIED'), COALESCE(l.status, 'UNKNOWN')
                        ORDER BY COUNT(l) DESC
                        """, LabActivityRow.class)
                .setParameter("hospitalId", hospitalId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    /**
     * Pharmacy stock valuation.
     *
     * <p>A snapshot, not a period report: the medicine master carries a current quantity with no
     * movement history, so historical valuations cannot be derived.</p>
     */
    public List<PharmacyStockRow> pharmacyStock() {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.report.PharmacyStockRow(
                                   m.name, m.dosage, m.stockQuantity, m.price)
                        FROM Medicine m
                        ORDER BY m.name ASC
                        """, PharmacyStockRow.class)
                .getResultList();
    }

    /**
     * Inventory valuation per item and warehouse, derived from the stock ledger.
     */
    public List<InventoryValuationRow> inventoryValuation(UUID hospitalId) {
        return entityManager.createQuery("""
                        SELECT new com.medical.health.dto.report.InventoryValuationRow(
                                   i.itemCode, i.name, w.name,
                                   COALESCE(SUM(e.quantityDelta), 0),
                                   i.unitCost, i.reorderLevel)
                        FROM StockLedgerEntry e
                        JOIN e.item i
                        JOIN e.warehouse w
                        WHERE (:hospitalId IS NULL OR i.hospital.id = :hospitalId)
                        GROUP BY i.id, i.itemCode, i.name, w.id, w.name, i.unitCost, i.reorderLevel
                        ORDER BY i.name ASC
                        """, InventoryValuationRow.class)
                .setParameter("hospitalId", hospitalId)
                .getResultList();
    }
}
