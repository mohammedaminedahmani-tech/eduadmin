package org.sid;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.sid.entites.AppUser;
import org.sid.entites.Enrollment;
import org.sid.entites.EnrollmentStatus;
import org.sid.entites.Payment;
import org.sid.entites.PaymentStatus;
import org.sid.entites.Role;
import org.sid.repository.AppUserRepository;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class DemoStudentsAppApplicationTests {

    @Autowired AppUserRepository userRepository;
    @Autowired EnrollmentRepository enrollmentRepository;
    @Autowired PaymentRepository paymentRepository;

    @Test
    void demoDataCoversAllRolesAndStatuses() {
        assertThat(userRepository.findAll()).extracting(AppUser::getRole).contains(Role.values());
        assertThat(userRepository.findAll()).extracting(AppUser::isEnabled).contains(true, false);
        assertThat(enrollmentRepository.findAll()).extracting(Enrollment::getStatus)
                .contains(EnrollmentStatus.values());
        assertThat(paymentRepository.findAll()).extracting(Payment::getStatus).contains(PaymentStatus.values());
    }

    @Test
    void passwordsAreEncoded() {
        assertThat(userRepository.findAll()).allMatch(u -> u.getPassword().startsWith("$2"));
    }

    @Test
    void enrollmentIsPaidOnlyWhenFeesAreCovered() {
        assertThat(enrollmentRepository.findAll()).allSatisfy(e -> {
            boolean covered = paymentRepository
                    .sumByEnrollment(e.getId(), List.of(PaymentStatus.VALIDATED))
                    .compareTo(e.getTotalFees()) >= 0;
            assertThat(e.getStatus() == EnrollmentStatus.PAID).isEqualTo(covered);
        });
    }

    @Test
    void sameStudentCannotEnrollTwiceInSameProgramAndYear() {
        Enrollment existing = enrollmentRepository.findAll().get(0);
        Enrollment duplicate = Enrollment.builder()
                .student(existing.getStudent())
                .program(existing.getProgram())
                .academicYear(existing.getAcademicYear())
                .status(EnrollmentStatus.PENDING)
                .totalFees(existing.getTotalFees())
                .requestedAt(LocalDateTime.now())
                .build();
        assertThatThrownBy(() -> enrollmentRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
