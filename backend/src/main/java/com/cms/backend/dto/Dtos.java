package com.cms.backend.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public class Dtos {

    public record RegisterOrgRequest(
            @NotBlank @Size(max = 150) String orgName,
            @NotBlank String orgType,
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Pattern(regexp = "^[0-9 +\\-]{7,15}$", message = "enter a valid phone number") String phone,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, message = "password must be at least 8 characters") String password) {}

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

    public record LoginResponse(String token, String name, String email, String role, String orgName) {}

    public record StatusRequest(@NotBlank String status) {}

    public record OrgView(Long id, String name, String type, String status, String ownerName,
                          String ownerEmail, String ownerPhone, LocalDateTime createdAt, long contacts) {}

    // ---- Owner area ----
    public record ContactReq(String name, String phone, String email, String group, String address, String notes) {}

    public record ContactView(Long id, String name, String phone, String email, String group, String address, String notes) {}

    public record ImportRequest(java.util.List<ContactReq> contacts) {}

    public record GroupReq(String name) {}

    public record GroupView(Long id, String name, long contacts) {}

    public record MemberReq(String name, String email, String role, String password) {}

    public record MemberView(Long id, String name, String email, String role, String status) {}
}
