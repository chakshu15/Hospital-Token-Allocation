package com.example.demo.api;

import com.example.demo.domain.enums.SlotStatus;
import com.example.demo.infrastructure.persistence.entity.DoctorEntity;
import com.example.demo.infrastructure.persistence.entity.PatientEntity;
import com.example.demo.infrastructure.persistence.entity.SlotCounterEntity;
import com.example.demo.infrastructure.persistence.entity.SlotEntity;
import com.example.demo.infrastructure.persistence.repository.SpringDataDoctorJpaRepository;
import com.example.demo.infrastructure.persistence.repository.SpringDataPatientJpaRepository;
import com.example.demo.infrastructure.persistence.repository.SpringDataSlotCounterJpaRepository;
import com.example.demo.infrastructure.persistence.repository.SpringDataSlotJpaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final SpringDataPatientJpaRepository patientRepository;
    private final SpringDataDoctorJpaRepository doctorRepository;
    private final SpringDataSlotJpaRepository slotRepository;
    private final SpringDataSlotCounterJpaRepository slotCounterRepository;

    public CatalogController(
            SpringDataPatientJpaRepository patientRepository,
            SpringDataDoctorJpaRepository doctorRepository,
            SpringDataSlotJpaRepository slotRepository,
            SpringDataSlotCounterJpaRepository slotCounterRepository
    ) {
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.slotRepository = slotRepository;
        this.slotCounterRepository = slotCounterRepository;
    }

    @PostMapping("/patients")
    public ResponseEntity<PatientResponse> createPatient(
            @RequestBody PatientCreateRequest request
    ) {
        PatientEntity entity = new PatientEntity();
        entity.setName(request.getName());
        patientRepository.save(entity);
        return ResponseEntity.ok(new PatientResponse(
                entity.getPatientId(),
                entity.getName(),
                entity.getCreatedAt()
        ));
    }

    @GetMapping("/patients/{patientId}")
    public ResponseEntity<PatientResponse> getPatient(
            @PathVariable UUID patientId
    ) {
        return patientRepository.findById(patientId)
                .map(entity -> ResponseEntity.ok(new PatientResponse(
                        entity.getPatientId(),
                        entity.getName(),
                        entity.getCreatedAt()
                )))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/doctors")
    public ResponseEntity<DoctorResponse> createDoctor(
            @RequestBody DoctorCreateRequest request
    ) {
        DoctorEntity entity = new DoctorEntity();
        entity.setName(request.getName());
        entity.setSpecialization(request.getSpecialization());
        entity.setActive(request.isActive());
        doctorRepository.save(entity);
        return ResponseEntity.ok(new DoctorResponse(
                entity.getDoctorId(),
                entity.getName(),
                entity.getSpecialization(),
                entity.isActive(),
                entity.getCreatedAt()
        ));
    }

    @GetMapping("/doctors/{doctorId}")
    public ResponseEntity<DoctorResponse> getDoctor(
            @PathVariable UUID doctorId
    ) {
        return doctorRepository.findById(doctorId)
                .map(entity -> ResponseEntity.ok(new DoctorResponse(
                        entity.getDoctorId(),
                        entity.getName(),
                        entity.getSpecialization(),
                        entity.isActive(),
                        entity.getCreatedAt()
                )))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/slots")
    public ResponseEntity<SlotResponse> createSlot(
            @RequestBody SlotCreateRequest request
    ) {
        if (!doctorRepository.existsById(request.getDoctorId())) {
            return ResponseEntity.badRequest().build();
        }

        SlotEntity slot = new SlotEntity();
        slot.setDoctorId(request.getDoctorId());
        slot.setSlotDate(request.getSlotDate());
        slot.setStartTime(request.getStartTime());
        slot.setEndTime(request.getEndTime());
        slot.setAllocationCutoff(request.getAllocationCutoff());
        slot.setNormalCapacity(request.getNormalCapacity());
        slot.setEmergencyCapacity(request.getEmergencyCapacity());
        slot.setStatus(request.getStatus() == null ? SlotStatus.OPEN : request.getStatus());
        slotRepository.save(slot);

        SlotCounterEntity counter = new SlotCounterEntity();
        counter.setSlotId(slot.getSlotId());
        counter.setNormalUsed(0);
        counter.setEmergencyUsed(0);
        slotCounterRepository.save(counter);

        return ResponseEntity.ok(new SlotResponse(
                slot.getSlotId(),
                slot.getDoctorId(),
                slot.getSlotDate(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getAllocationCutoff(),
                slot.getNormalCapacity(),
                slot.getEmergencyCapacity(),
                slot.getStatus(),
                slot.getCreatedAt()
        ));
    }

    @GetMapping("/slots/{slotId}")
    public ResponseEntity<SlotResponse> getSlot(
            @PathVariable UUID slotId
    ) {
        return slotRepository.findById(slotId)
                .map(slot -> ResponseEntity.ok(new SlotResponse(
                        slot.getSlotId(),
                        slot.getDoctorId(),
                        slot.getSlotDate(),
                        slot.getStartTime(),
                        slot.getEndTime(),
                        slot.getAllocationCutoff(),
                        slot.getNormalCapacity(),
                        slot.getEmergencyCapacity(),
                        slot.getStatus(),
                        slot.getCreatedAt()
                )))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public static class PatientCreateRequest {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    public static class PatientResponse {
        private final UUID patientId;
        private final String name;
        private final LocalDateTime createdAt;

        public PatientResponse(UUID patientId, String name, LocalDateTime createdAt) {
            this.patientId = patientId;
            this.name = name;
            this.createdAt = createdAt;
        }

        public UUID getPatientId() {
            return patientId;
        }

        public String getName() {
            return name;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }

    public static class DoctorCreateRequest {
        private String name;
        private String specialization;
        private boolean active = true;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getSpecialization() {
            return specialization;
        }

        public void setSpecialization(String specialization) {
            this.specialization = specialization;
        }

        public boolean isActive() {
            return active;
        }

        public void setActive(boolean active) {
            this.active = active;
        }
    }

    public static class DoctorResponse {
        private final UUID doctorId;
        private final String name;
        private final String specialization;
        private final boolean active;
        private final LocalDateTime createdAt;

        public DoctorResponse(
                UUID doctorId,
                String name,
                String specialization,
                boolean active,
                LocalDateTime createdAt
        ) {
            this.doctorId = doctorId;
            this.name = name;
            this.specialization = specialization;
            this.active = active;
            this.createdAt = createdAt;
        }

        public UUID getDoctorId() {
            return doctorId;
        }

        public String getName() {
            return name;
        }

        public String getSpecialization() {
            return specialization;
        }

        public boolean isActive() {
            return active;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }

    public static class SlotCreateRequest {
        private UUID doctorId;
        private LocalDate slotDate;
        private LocalTime startTime;
        private LocalTime endTime;
        private LocalDateTime allocationCutoff;
        private int normalCapacity;
        private int emergencyCapacity;
        private SlotStatus status;

        public UUID getDoctorId() {
            return doctorId;
        }

        public void setDoctorId(UUID doctorId) {
            this.doctorId = doctorId;
        }

        public LocalDate getSlotDate() {
            return slotDate;
        }

        public void setSlotDate(LocalDate slotDate) {
            this.slotDate = slotDate;
        }

        public LocalTime getStartTime() {
            return startTime;
        }

        public void setStartTime(LocalTime startTime) {
            this.startTime = startTime;
        }

        public LocalTime getEndTime() {
            return endTime;
        }

        public void setEndTime(LocalTime endTime) {
            this.endTime = endTime;
        }

        public LocalDateTime getAllocationCutoff() {
            return allocationCutoff;
        }

        public void setAllocationCutoff(LocalDateTime allocationCutoff) {
            this.allocationCutoff = allocationCutoff;
        }

        public int getNormalCapacity() {
            return normalCapacity;
        }

        public void setNormalCapacity(int normalCapacity) {
            this.normalCapacity = normalCapacity;
        }

        public int getEmergencyCapacity() {
            return emergencyCapacity;
        }

        public void setEmergencyCapacity(int emergencyCapacity) {
            this.emergencyCapacity = emergencyCapacity;
        }

        public SlotStatus getStatus() {
            return status;
        }

        public void setStatus(SlotStatus status) {
            this.status = status;
        }
    }

    public static class SlotResponse {
        private final UUID slotId;
        private final UUID doctorId;
        private final LocalDate slotDate;
        private final LocalTime startTime;
        private final LocalTime endTime;
        private final LocalDateTime allocationCutoff;
        private final int normalCapacity;
        private final int emergencyCapacity;
        private final SlotStatus status;
        private final LocalDateTime createdAt;

        public SlotResponse(
                UUID slotId,
                UUID doctorId,
                LocalDate slotDate,
                LocalTime startTime,
                LocalTime endTime,
                LocalDateTime allocationCutoff,
                int normalCapacity,
                int emergencyCapacity,
                SlotStatus status,
                LocalDateTime createdAt
        ) {
            this.slotId = slotId;
            this.doctorId = doctorId;
            this.slotDate = slotDate;
            this.startTime = startTime;
            this.endTime = endTime;
            this.allocationCutoff = allocationCutoff;
            this.normalCapacity = normalCapacity;
            this.emergencyCapacity = emergencyCapacity;
            this.status = status;
            this.createdAt = createdAt;
        }

        public UUID getSlotId() {
            return slotId;
        }

        public UUID getDoctorId() {
            return doctorId;
        }

        public LocalDate getSlotDate() {
            return slotDate;
        }

        public LocalTime getStartTime() {
            return startTime;
        }

        public LocalTime getEndTime() {
            return endTime;
        }

        public LocalDateTime getAllocationCutoff() {
            return allocationCutoff;
        }

        public int getNormalCapacity() {
            return normalCapacity;
        }

        public int getEmergencyCapacity() {
            return emergencyCapacity;
        }

        public SlotStatus getStatus() {
            return status;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }
}
