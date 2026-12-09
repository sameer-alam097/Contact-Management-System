package com.cms.backend.repository;

import com.cms.backend.model.ContactGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ContactGroupRepository extends JpaRepository<ContactGroup, Long> {
    List<ContactGroup> findByOrganizationIdOrderByNameAsc(Long organizationId);
    long deleteByOrganizationId(Long organizationId);
    Optional<ContactGroup> findByIdAndOrganizationId(Long id, Long organizationId);
    Optional<ContactGroup> findByOrganizationIdAndNameIgnoreCase(Long organizationId, String name);
}
