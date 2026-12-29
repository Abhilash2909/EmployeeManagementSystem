package com.abhi.employment.repository;

import com.abhi.employment.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Optional<User> findByEmployeeId(Long employeeId);
    boolean existsByEmployeeId(Long employeeId);

    @Query("SELECT u.employee.id FROM User u WHERE u.username = :username")
    Optional<Long> findEmployeeIdByUsername(@Param("username") String username);

    @Query("SELECT u FROM User u WHERE u.employee IS NULL " +
           "AND u.role <> com.abhi.employment.enums.Role.ROLE_ADMIN " +
           "AND (u.pendingApproval = true OR u.enabled = true) ORDER BY u.id")
    List<User> findUnlinkedAccounts();
}
