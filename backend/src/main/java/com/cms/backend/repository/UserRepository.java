package com.cms.backend.repository;

import com.cms.backend.model.AppUser;
import com.cms.backend.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByRole(Role role);
    Optional<AppUser> findFirstByOrganizationIdAndRole(Long organizationId, Role role);
    List<AppUser> findByOrganizationIdAndRoleOrderByNameAsc(Long organizationId, Role role);
    Optional<AppUser> findByIdAndOrganizationId(Long id, Long organizationId);
    long deleteByOrganizationId(Long organizationId);
}
