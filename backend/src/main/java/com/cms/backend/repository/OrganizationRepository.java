package com.cms.backend.repository;

import com.cms.backend.model.OrgStatus;
import com.cms.backend.model.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    long countByStatus(OrgStatus status);
    List<Organization> findAllByOrderByCreatedAtDesc();
    List<Organization> findByStatusOrderByCreatedAtDesc(OrgStatus status);
    List<Organization> findByStatusAndAutoApproveAtBefore(OrgStatus status, LocalDateTime time);
}
