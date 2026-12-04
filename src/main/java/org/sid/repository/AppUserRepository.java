package org.sid.repository;

import java.util.List;
import java.util.Optional;

import org.sid.entites.AppUser;
import org.sid.entites.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    @EntityGraph(attributePaths = "student")
    @Query("""
            select u from AppUser u
            where (lower(u.email) like :search or lower(u.fullName) like :search)
              and (:role is null or u.role = :role)
              and (:enabled is null or u.enabled = :enabled)
            """)
    Page<AppUser> search(String search, Role role, Boolean enabled, Pageable pageable);

    @EntityGraph(attributePaths = "student")
    Optional<AppUser> findByEmail(String email);

    Optional<AppUser> findByStudentId(String studentId);

    List<AppUser> findByRoleAndEnabledTrue(Role role);

    boolean existsByEmail(String email);

    boolean existsByEmailAndStudentCode(String email, String studentCode);

    long countByEnabled(boolean enabled);

    @Query("select u.role as role, count(u) as total from AppUser u group by u.role")
    List<RoleCount> countByRole();

    interface RoleCount {
        Role getRole();
        Long getTotal();
    }
}
