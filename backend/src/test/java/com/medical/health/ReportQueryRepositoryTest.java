package com.medical.health;

import com.medical.health.dto.report.DoctorActivityRow;
import com.medical.health.dto.report.InventoryValuationRow;
import com.medical.health.dto.report.LabActivityRow;
import com.medical.health.dto.report.PatientRegistrationRow;
import com.medical.health.dto.report.RevenueRow;
import com.medical.health.dto.report.StatusCountRow;
import com.medical.health.entity.Appointment;
import com.medical.health.entity.Billing;
import com.medical.health.entity.Department;
import com.medical.health.entity.Doctor;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.ItemCategory;
import com.medical.health.entity.LabOrder;
import com.medical.health.entity.Patient;
import com.medical.health.entity.StockLedgerEntry;
import com.medical.health.entity.StockMovementType;
import com.medical.health.entity.Warehouse;
import com.medical.health.repository.ReportQueryRepository;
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
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Executes the reporting aggregations against a real SQL engine.
 *
 * <p>These queries use constructs the mocked service tests cannot exercise: an ad-hoc join from
 * Billing onto Patient (Billing holds a raw id, not an association), CASE WHEN aggregates, and
 * COALESCE inside GROUP BY.</p>
 */
@DataJpaTest
@Import(ReportQueryRepository.class)
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ReportQueryRepositoryTest {

    private static final Instant FROM = Instant.now().minus(7, ChronoUnit.DAYS);
    private static final Instant TO = Instant.now().plus(1, ChronoUnit.DAYS);

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private ReportQueryRepository reportQueryRepository;

    private Hospital hospital;
    private Patient patient;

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
        patient.setGender("FEMALE");
        patient.setHospital(hospital);
        entityManager.persist(patient);
    }

    @Test
    void revenueShouldGroupByStatusAndReachHospitalThroughThePatient() {
        billing("PAID", "120.00");
        billing("PAID", "80.00");
        billing("PENDING", "50.00");
        entityManager.flush();

        List<RevenueRow> rows = reportQueryRepository.revenueByStatus(hospital.getId(), FROM, TO);

        assertEquals(2, rows.size());
        RevenueRow paid = rows.stream().filter(r -> r.status().equals("PAID")).findFirst().orElseThrow();
        assertEquals(2, paid.invoiceCount());
        assertEquals(0, new BigDecimal("200.00").compareTo(paid.totalAmount()));
    }

    @Test
    void revenueShouldExcludeOtherHospitals() {
        Hospital other = new Hospital();
        other.setName("Other Hospital");
        other.setCode("OH-001");
        entityManager.persist(other);

        Patient otherPatient = new Patient();
        otherPatient.setPatientNumber("P-999");
        otherPatient.setFirstName("Other");
        otherPatient.setLastName("Patient");
        otherPatient.setHospital(other);
        entityManager.persist(otherPatient);

        billing("PAID", "100.00");
        Billing foreign = new Billing();
        foreign.setPatientId(otherPatient.getId());
        foreign.setInsurancePolicyNumber("INS-2");
        foreign.setAmount(new BigDecimal("999.00"));
        foreign.setStatus("PAID");
        entityManager.persist(foreign);
        entityManager.flush();

        List<RevenueRow> scoped = reportQueryRepository.revenueByStatus(hospital.getId(), FROM, TO);
        List<RevenueRow> unscoped = reportQueryRepository.revenueByStatus(null, FROM, TO);

        assertEquals(0, new BigDecimal("100.00").compareTo(scoped.get(0).totalAmount()));
        assertEquals(0, new BigDecimal("1099.00").compareTo(unscoped.get(0).totalAmount()));
    }

    @Test
    void revenueShouldExcludeRecordsOutsideThePeriod() {
        billing("PAID", "100.00");
        entityManager.flush();

        List<RevenueRow> rows = reportQueryRepository.revenueByStatus(hospital.getId(),
                Instant.now().minus(30, ChronoUnit.DAYS), Instant.now().minus(20, ChronoUnit.DAYS));

        assertTrue(rows.isEmpty());
    }

    @Test
    void patientRegistrationsShouldGroupByGenderAndCoalesceNulls() {
        Patient unspecified = new Patient();
        unspecified.setPatientNumber("P-002");
        unspecified.setFirstName("No");
        unspecified.setLastName("Gender");
        unspecified.setHospital(hospital);
        entityManager.persist(unspecified);
        entityManager.flush();

        List<PatientRegistrationRow> rows = reportQueryRepository.patientRegistrations(hospital.getId(), FROM, TO);

        assertEquals(2, rows.size());
        assertTrue(rows.stream().anyMatch(r -> r.gender().equals("UNSPECIFIED") && r.patientCount() == 1));
        assertTrue(rows.stream().anyMatch(r -> r.gender().equals("FEMALE") && r.patientCount() == 1));
    }

    @Test
    void doctorActivityShouldCountCompletedSeparately() {
        Doctor doctor = doctor();
        appointment(doctor, "COMPLETED");
        appointment(doctor, "COMPLETED");
        appointment(doctor, "PENDING");
        entityManager.flush();

        List<DoctorActivityRow> rows = reportQueryRepository.doctorActivity(hospital.getId(), FROM, TO);

        assertEquals(1, rows.size());
        assertEquals("Meera Iyer", rows.get(0).doctorName());
        assertEquals(3, rows.get(0).appointmentCount());
        assertEquals(2, rows.get(0).completedCount());
    }

    @Test
    void appointmentsShouldGroupByStatus() {
        Doctor doctor = doctor();
        appointment(doctor, "COMPLETED");
        appointment(doctor, "CANCELLED");
        appointment(doctor, "CANCELLED");
        entityManager.flush();

        List<StatusCountRow> rows = reportQueryRepository.appointmentsByStatus(hospital.getId(), FROM, TO);

        assertEquals(2, rows.size());
        assertEquals("CANCELLED", rows.get(0).status());
        assertEquals(2, rows.get(0).count());
    }

    @Test
    void labActivityShouldGroupByTestAndStatus() {
        labOrder("CBC", "COMPLETED");
        labOrder("CBC", "COMPLETED");
        labOrder("CBC", "PENDING");
        labOrder("LIPID", "PENDING");
        entityManager.flush();

        List<LabActivityRow> rows = reportQueryRepository.labActivity(hospital.getId(), FROM, TO);

        assertEquals(3, rows.size());
        assertEquals(4, rows.stream().mapToLong(LabActivityRow::orderCount).sum());
    }

    @Test
    void inventoryValuationShouldAggregateTheLedgerPerItemAndWarehouse() {
        Warehouse warehouse = new Warehouse();
        warehouse.setHospital(hospital);
        warehouse.setCode("CENTRAL");
        warehouse.setName("Central Store");
        entityManager.persist(warehouse);

        InventoryItem item = new InventoryItem();
        item.setHospital(hospital);
        item.setItemCode("GLV-001");
        item.setName("Gloves");
        item.setCategory(ItemCategory.CONSUMABLE);
        item.setUnitOfMeasure("BOX");
        item.setReorderLevel(20);
        item.setUnitCost(new BigDecimal("2.50"));
        entityManager.persist(item);

        ledger(item, warehouse, StockMovementType.RECEIPT, 100);
        ledger(item, warehouse, StockMovementType.ISSUE, -40);
        entityManager.flush();

        List<InventoryValuationRow> rows = reportQueryRepository.inventoryValuation(hospital.getId());

        assertEquals(1, rows.size());
        assertEquals(60, rows.get(0).quantityOnHand());
        assertEquals(0, new BigDecimal("2.50").compareTo(rows.get(0).unitCost()));
    }

    private void billing(String status, String amount) {
        Billing billing = new Billing();
        billing.setPatientId(patient.getId());
        billing.setInsurancePolicyNumber("INS-1");
        billing.setAmount(new BigDecimal(amount));
        billing.setStatus(status);
        entityManager.persist(billing);
    }

    private Doctor doctor() {
        Department department = new Department();
        department.setHospital(hospital);
        department.setName("Cardiology");
        department.setCode("CARD");
        entityManager.persist(department);

        Doctor doctor = new Doctor();
        doctor.setDoctorNumber("D-001");
        doctor.setFirstName("Meera");
        doctor.setLastName("Iyer");
        doctor.setSpecialization("CARDIOLOGY");
        doctor.setConsultationFee(500.0);
        doctor.setDepartment(department);
        entityManager.persist(doctor);
        return doctor;
    }

    private void appointment(Doctor doctor, String status) {
        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentTime(LocalDateTime.now().plusDays(1));
        appointment.setStatus(status);
        entityManager.persist(appointment);
    }

    private void labOrder(String testName, String status) {
        LabOrder order = new LabOrder();
        order.setPatient(patient);
        order.setTestName(testName);
        order.setStatus(status);
        entityManager.persist(order);
    }

    private void ledger(InventoryItem item, Warehouse warehouse, StockMovementType type, int delta) {
        StockLedgerEntry entry = new StockLedgerEntry();
        entry.setItem(item);
        entry.setWarehouse(warehouse);
        entry.setMovementType(type);
        entry.setQuantityDelta(delta);
        entry.setPerformedBy("tester");
        entityManager.persist(entry);
    }
}
