package com.thdc.sems.infrastructure.config;

import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.user.model.Role;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Validates that critical database constraints (UNIQUE, NOT NULL, FK)
 * are correctly enforced at the PostgreSQL layer via JPA/Hibernate.
 *
 * <p>These tests seed real entities and attempt constraint violations
 * that must be rejected by the database.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@SpringBootTest
@Import(TestContainersConfig.class)
@ActiveProfiles("test")
class DatabaseIntegrityTest {

    @Autowired private UserRepository userRepository;
    @Autowired private EmployeeRepository employeeRepository;

    private Role role;

    @BeforeEach
    void setUp() {
        role = Role.builder().name("EMPLOYEE").permissions(new HashSet<>()).build();
    }

    // ---- user constraints ----

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("Unique username constraint — duplicate username throws DataIntegrityViolationException")
    void duplicateUsername_throws() {
        User user1 = makeUser("unique.user", "a@test.com", "EMP001");
        userRepository.save(user1);
        userRepository.flush(); // force INSERT

        User user2 = makeUser("unique.user", "b@test.com", "EMP002"); // same username

        assertThatThrownBy(() -> userRepository.save(user2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("Unique email constraint — duplicate email throws DataIntegrityViolationException")
    void duplicateEmail_throws() {
        User user1 = makeUser("user.a", "same@test.com", "EMP001");
        userRepository.save(user1);
        userRepository.flush();

        User user2 = makeUser("user.b", "same@test.com", "EMP002"); // same email

        assertThatThrownBy(() -> userRepository.save(user2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("NOT NULL username constraint — blank username throws on save")
    void blankUsername_throws() {
        User user = makeUser(null, "nullable@test.com", "EMP001");

        assertThatThrownBy(() -> userRepository.save(user))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("NOT NULL password constraint — blank password throws on save")
    void blankPassword_throws() {
        User user = new User();
        user.setUsername("nopass.user");
        user.setPassword(null); // NOT NULL violation
        user.setEmail("nopass@test.com");

        assertThatThrownBy(() -> userRepository.save(user))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("NOT NULL email constraint — blank email throws on save")
    void blankEmail_throws() {
        User user = new User();
        user.setUsername("noemail.user");
        user.setPassword("encoded");
        user.setEmail(null); // NOT NULL + UNIQUE constraint

        assertThatThrownBy(() -> userRepository.save(user))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---- employee constraints ----

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("Unique employee_code constraint — duplicate code throws")
    void duplicateEmployeeCode_throws() {
        Employee emp1 = makeEmployee("DUP001", "emp.a@test.com");
        employeeRepository.save(emp1);
        employeeRepository.flush();

        Employee emp2 = makeEmployee("DUP001", "emp.b@test.com"); // same code

        assertThatThrownBy(() -> employeeRepository.save(emp2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("Unique employee email constraint — duplicate email throws")
    void duplicateEmployeeEmail_throws() {
        Employee emp1 = makeEmployee("EMP901", "dup@test.com");
        employeeRepository.save(emp1);
        employeeRepository.flush();

        Employee emp2 = makeEmployee("EMP902", "dup@test.com"); // same email

        assertThatThrownBy(() -> employeeRepository.save(emp2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("NOT NULL employee_code constraint — blank code throws")
    void blankEmployeeCode_throws() {
        Employee emp = Employee.builder()
                .employeeCode(null) // NOT NULL
                .firstName("Test")
                .lastName("Emp")
                .email("codeless@test.com")
                .gender(Employee.Gender.MALE)
                .dateOfJoining(LocalDate.now())
                .status(Employee.EmployeeStatus.ACTIVE)
                .build();

        assertThatThrownBy(() -> employeeRepository.save(emp))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("NOT NULL date_of_joining constraint — missing DOJ throws")
    void blankDateOfJoining_throws() {
        Employee emp = Employee.builder()
                .employeeCode("EMP910")
                .firstName("Test")
                .lastName("Emp")
                .email("nodoj@test.com")
                .gender(Employee.Gender.MALE)
                .dateOfJoining(null) // NOT NULL
                .status(Employee.EmployeeStatus.ACTIVE)
                .build();

        assertThatThrownBy(() -> employeeRepository.save(emp))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---- soft-delete constraints (if applicable) ----

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("Soft-deleted user still occupies unique username — re-creating same name fails")
    void softDeletedUser_stillBlocksUsername() {
        User user = makeUser("softdel.user", "sd@test.com", "EMP001");
        userRepository.save(user);
        userRepository.flush();

        // Soft-delete (the app marks deleted=true rather than physical DELETE)
        user.setEnabled(false);
        userRepository.save(user);
        userRepository.flush();

        // Attempting to create another user with the same username
        User user2 = makeUser("softdel.user", "sd2@test.com", "EMP002");

        assertThatThrownBy(() -> userRepository.save(user2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---- helpers ----

    private User makeUser(String username, String email, String empCode) {
        return User.builder()
                .username(username)
                .password("encoded")
                .email(email)
                .roles(new HashSet<>())
                .enabled(true)
                .build();
    }

    private Employee makeEmployee(String code, String email) {
        return Employee.builder()
                .employeeCode(code)
                .firstName("Test")
                .lastName("Emp")
                .email(email)
                .gender(Employee.Gender.MALE)
                .dateOfJoining(LocalDate.now())
                .status(Employee.EmployeeStatus.ACTIVE)
                .build();
    }
}