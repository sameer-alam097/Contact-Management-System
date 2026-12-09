package com.cms.backend.repository;

import com.cms.backend.model.Contact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ContactRepository extends JpaRepository<Contact, Long> {
    List<Contact> findByOrganizationIdOrderByNameAsc(Long organizationId);
    Optional<Contact> findByIdAndOrganizationId(Long id, Long organizationId);
    long countByOrganizationId(Long organizationId);
    long countByContactGroupId(Long groupId);
    long deleteByOrganizationId(Long organizationId);

    @Modifying
    @Query("update Contact c set c.contactGroup = null where c.contactGroup.id = :gid")
    void clearGroup(@Param("gid") Long groupId);
}
