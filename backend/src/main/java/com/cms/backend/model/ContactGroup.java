package com.cms.backend.model;

import jakarta.persistence.*;

@Entity
@Table(name = "contact_groups", indexes = @Index(name = "idx_group_org", columnList = "organization_id"))
public class ContactGroup {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "organization_id", nullable = false)
    private Long organizationId;
    @Column(nullable = false, length = 30)
    private String name;

    public Long getId() { return id; }
    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
