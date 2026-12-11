package com.cms.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "organizations")
public class Organization {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(nullable = false, length = 60)
    private String type;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private OrgStatus status = OrgStatus.PENDING;
    private LocalDateTime createdAt = LocalDateTime.now();
    /** When this PENDING organization is approved automatically. Admin can still approve or reject before that. */
    private LocalDateTime autoApproveAt;

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public OrgStatus getStatus() { return status; }
    public void setStatus(OrgStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getAutoApproveAt() { return autoApproveAt; }
    public void setAutoApproveAt(LocalDateTime autoApproveAt) { this.autoApproveAt = autoApproveAt; }
}
