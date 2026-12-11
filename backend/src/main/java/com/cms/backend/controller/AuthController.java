package com.cms.backend.controller;

import com.cms.backend.dto.Dtos.*;
import com.cms.backend.exception.ApiException;
import com.cms.backend.model.*;
import com.cms.backend.repository.OrganizationRepository;
import com.cms.backend.repository.UserRepository;
import com.cms.backend.security.JwtUtil;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final OrganizationRepository orgs;
    private final PasswordEncoder enc;
    private final JwtUtil jwt;

    public AuthController(UserRepository users, OrganizationRepository orgs, PasswordEncoder enc, JwtUtil jwt) {
        this.users = users;
        this.orgs = orgs;
        this.enc = enc;
        this.jwt = jwt;
    }

    /** Organization signup: creates a PENDING organization and its Owner user. CMS Team approves it. */
    @PostMapping("/register-org")
    @Transactional
    public Map<String, String> register(@Valid @RequestBody RegisterOrgRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email))
            throw new ApiException(409, "EMAIL_EXISTS", "An account with this email already exists");

        Organization o = new Organization();
        o.setName(r.orgName().trim());
        o.setType(r.orgType().trim());
        // approved automatically after 10 to 30 seconds (Admin can still approve or reject sooner)
        o.setAutoApproveAt(LocalDateTime.now().plusSeconds(ThreadLocalRandom.current().nextInt(10, 31)));
        o = orgs.save(o);

        AppUser u = new AppUser();
        u.setName(r.name().trim());
        u.setEmail(email);
        u.setPhone(r.phone().trim());
        u.setPasswordHash(enc.encode(r.password()));
        u.setRole(Role.OWNER);
        u.setOrganization(o);
        users.save(u);

        return Map.of("message", "Request submitted. Your organization will be approved automatically in about 10 to 30 seconds. Then you can log in.");
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest r) {
        AppUser u = users.findByEmail(r.email().trim().toLowerCase())
                .filter(x -> enc.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(401, "INVALID", "Incorrect email or password"));

        if (u.getStatus() == UserStatus.BLOCKED)
            throw new ApiException(403, "USER_BLOCKED", "Your account is blocked. Please contact your Organization Owner account.");

        if (u.getRole() != Role.CMS_TEAM) {
            Organization org = u.getOrganization();
            if (org.getStatus() == OrgStatus.PENDING && org.getAutoApproveAt() != null
                    && !org.getAutoApproveAt().isAfter(LocalDateTime.now())) {
                org.setStatus(OrgStatus.APPROVED);
                orgs.save(org);
            }
            switch (u.getOrganization().getStatus()) {
                case PENDING -> throw new ApiException(403, "ORG_PENDING", "Approval pending. It is approved automatically within 10 to 30 seconds, please try again shortly.");
                case REJECTED -> throw new ApiException(403, "ORG_REJECTED", "Your organization's request was rejected.");
                case BLOCKED -> throw new ApiException(403, "ORG_BLOCKED", "Your organization is blocked. Please contact Admin.");
                default -> { }
            }
        }

        String orgName = u.getOrganization() == null ? null : u.getOrganization().getName();
        return new LoginResponse(jwt.generate(u), u.getName(), u.getEmail(), u.getRole().name(), orgName);
    }
}
