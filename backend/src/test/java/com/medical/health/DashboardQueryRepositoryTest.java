package com.medical.health;

import com.medical.health.dto.dashboard.DailyValueRow;
import com.medical.health.dto.dashboard.LabelCountRow;
import com.medical.health.entity.Appointment;
import com.medical.health.entity.Billing;
import com.medical.health.entity.Department;
import com.medical.health.entity.Doctor;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.IpdAdmission;
import com.medical.health.entity.ItemCategory;
import com.medical.health.entity.LabOrder;
import com.medical.health.entity.Medicine;
import com.medical.health.entity.Patient;
import com.medical.health.entity.StockLedgerEntry;
import com.medical.health.entity.StockMovementType;
import com.medical.health.entity.Warehouse;
import com.medical.health.repository.DashboardQueryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Executes the dashboard aggregations against a real SQL engine.
 *
 * <p>Most valuable for the trend queries, which group by a {@code CAST(... AS date)} of a
 * timestamp — a construct the mocked service tests cannot validate at all.</p>
 */
@DataJpaTest
@Import(DashboardQueryRepository.class)
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DashboardQueryRepositoryTest {

    private static final Instant WINDOW_START = DashboardQueryRepository.startOfDay(LocalDate.now().minusDays(13));
    private static final Instant WINDOW_END = DashboardQueryRepository.startOfDay(LocalDate.now().plusDays(1));

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private DashboardQueryRepository dashboardQueryRepository;

    private Hospital hospital;
    private Patient patient;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        hospital = new Hospital();
        hospital.setName("General Hospital");
        hospital.setCode("GH-001");
        entityManager.persist(hospital);

        patient = new Patient();
        patient.setPatientNumber("P-001");
        patient.setFirstName("Asha");
        patient.setLastName("Rao");
        patient.setHospital(hospital);
        entityManager.persist(patient);

        Department department = new Department();
        department.setHospital(hospital);
        department.setName("Cardiology");
        department.setCode("CARD");
        entityManager.persist(department);

        doctor = new Doctor();
        doctor.setDoctorNumber("D-001");
        doctor.setFirstName("Meera");
        doctor.setLastName("Iyer");
        doctor.setConsultationFee(500.0);
        doctor.setDepartment(department);
        entityManager.persist(doctor);
    }

    @Test
    void revenueTrendShouldGroupByCalendarDay() {
        billing("100.00");
        billing("50.00");
        entityManager.flush();

        List<DailyValueRow> trend = dashboardQueryRepository.revenueTrend(hospital.getId(), WINDOW_START, WINDOW_END);

        // Both billings were created today, so they must collapse into a single dated row.
        assertEquals(1, trend.size());
        assertEquals(LocalDate.now(), trend.get(0).day());
        assertEquals(0, new BigDecimal("150.00").compareTo(trend.get(0).value()));
    }

    @Test
    void appointmentTrendShouldGroupByCalendarDay() {
        appointment("PENDING");
        appointment("COMPLETED");
        entityManager.flush();

        List<DailyValueRow> trend = dashboardQueryRepository.appointmentTrend(
                hospital.getId(), null, WINDOW_START, WINDOW_END);

        assertEquals(1, trend.size());
        assertEquals(LocalDate.now(), trend.get(0).day());
        assertEquals(0, new BigDecimal("2").compareTo(trend.get(0).value()));
    }

    @Test
    void appointmentCountsShouldBeScopedByDoctorWhenRequested() {
        appointment("PENDING");
        appointment("COMPLETED");
        entityManager.flush();

        assertEquals(2, dashboardQueryRepository.countAppointments(hospital.getId(), null, WINDOW_START, WINDOW_END));
        assertEquals(2, dashboardQueryRepository.countAppointments(
                hospital.getId(), doctor.getId(), WINDOW_START, WINDOW_END));
        assertEquals(0, dashboardQueryRepository.countAppointments(
                hospital.getId(), java.util.UUID.randomUUID(), WINDOW_START, WINDOW_END));
    }

    @Test
    void activeAdmissionsShouldExcludeDischargedPatients() {
        admission("ICU", "ADMITTED");
        admission("GENERAL", "ADMITTED");
        admission("GENERAL", "DISCHARGED");
        entityManager.flush();

        assertEquals(2, dashboardQueryRepository.countActiveAdmissions(hospital.getId()));
    }

    @Test
    void occupancyByWardShouldCountOnlyActiveAdmissions() {
        admission("ICU", "ADMITTED");
        admission("ICU", "ADMITTED");
        admission("GENERAL", "ADMITTED");
        admission("ICU", "DISCHARGED");
        entityManager.flush();

        List<LabelCountRow> wards = dashboardQueryRepository.occupancyByWard(hospital.getId());

        assertEquals(2, wards.size());
        assertEquals("ICU", wards.get(0).label());
        assertEquals(2, wards.get(0).count());
    }

    @Test
    void pendingLabOrdersShouldExcludeCompletedOnes() {
        labOrder("CBC", "PENDING");
        labOrder("CBC", "PROCESSING");
        labOrder("LIPID", "COMPLETED");
        entityManager.flush();

        assertEquals(2, dashboardQueryRepository.countPendingLabOrders(hospital.getId()));
    }

    @Test
    void pharmacyStockValueShouldMultiplyQuantityByPrice() {
        medicine("Paracetamol", 100, 2.5);
        medicine("Amoxicillin", 10, 10.0);
        entityManager.flush();

        assertEquals(0, new BigDecimal("350.0").compareTo(dashboardQueryRepository.pharmacyStockValue()));
    }

    @Test
    void lowStockLinesShouldCountItemWarehousePairsAtOrBelowReorderLevel() {
        Warehouse warehouse = new Warehouse();
        warehouse.setHospital(hospital);
        warehouse.setCode("CENTRAL");
        warehouse.setName("Central Store");
        entityManager.persist(warehouse);

        InventoryItem low = item("GLV-001", "Gloves", 20);
        InventoryItem healthy = item("MSK-001", "Masks", 10);
        ledger(low, warehouse, 15);
        ledger(healthy, warehouse, 500);
        entityManager.flush();

        assertEquals(1, dashboardQueryRepository.countLowStockLines(hospital.getId()));
    }

    @Test
    void topDoctorsShouldBeOrderedByVolumeAndLimited() {
        appointment("PENDING");
        appointment("PENDING");
        entityManager.flush();

        List<LabelCountRow> top = dashboardQueryRepository.topDoctors(
                hospital.getId(), WINDOW_START, WINDOW_END, 5);

        assertEquals(1, top.size());
        assertEquals("Meera Iyer", top.get(0).label());
        assertEquals(2, top.get(0).count());
    }

    @Test
    void hospitalScopeShouldExcludeOtherHospitals() {
        appointment("PENDING");
        entityManager.flush();

        assertTrue(dashboardQueryRepository.countAppointments(
                java.util.UUID.randomUUID(), null, WINDOW_START, WINDOW_END) == 0);
    }

    private void billing(String amount) {
        Billing billing = new Billing();
        billing.setPatientId(patient.getId());
        billing.setInsurancePolicyNumber("INS-1");
        billing.setAmount(new BigDecimal(amount));
        billing.setStatus("PAID");
        entityManager.persist(billing);
    }

    private void appointment(String status) {
        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentTime(LocalDateTime.now().plusDays(1));
        appointment.setStatus(status);
        entityManager.persist(appointment);
    }

    private void admission(String ward, String status) {
        IpdAdmission admission = new IpdAdmission();
        admission.setPatient(patient);
        admission.setWard(ward);
        admission.setBedNumber("B-1");
        admission.setAdmissionDate(LocalDate.now());
        admission.setStatus(status);
        entityManager.persist(admission);
    }

    private void labOrder(String testName, String status) {
        LabOrder order = new LabOrder();
        order.setPatient(patient);
        order.setTestName(testName);
        order.setStatus(status);
        entityManager.persist(order);
    }

    private void medicine(String name, int quantity, double price) {
        Medicine medicine = new Medicine();
        medicine.setName(name);
        medicine.setDosage("500mg");
        medicine.setStockQuantity(quantity);
        medicine.setPrice(price);
        entityManager.persist(medicine);
    }

    private InventoryItem item(String code, String name, int reorderLevel) {
        InventoryItem item = new InventoryItem();
        item.setHospital(hospital);
        item.setItemCode(code);
        item.setName(name);
        item.setCategory(ItemCategory.CONSUMABLE);
        item.setUnitOfMeasure("BOX");
        item.setReorderLevel(reorderLevel);
        item.setUnitCost(new BigDecimal("2.00"));
        entityManager.persist(item);
        return item;
    }

    private void ledger(InventoryItem item, Warehouse warehouse, int delta) {
        StockLedgerEntry entry = new StockLedgerEntry();
        entry.setItem(item);
        entry.setWarehouse(warehouse);
        entry.setMovementType(StockMovementType.RECEIPT);
        entry.setQuantityDelta(delta);
        entry.setPerformedBy("tester");
        entityManager.persist(entry);
    }
}
