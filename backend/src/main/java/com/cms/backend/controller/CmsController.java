package com.cms.backend.controller;

import com.cms.backend.dto.Dtos.*;
import com.cms.backend.exception.ApiException;
import com.cms.backend.model.*;
import com.cms.backend.repository.ContactGroupRepository;
import com.cms.backend.repository.ContactRepository;
import com.cms.backend.repository.OrganizationRepository;
import com.cms.backend.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** CMS Team only (AuthInterceptor checks the role). */
@RestController
@RequestMapping("/api/cms")
public class CmsController {
    private final OrganizationRepository orgs;
    private final UserRepository users;
    private final ContactRepository contacts;
    private final ContactGroupRepository groups;

    public CmsController(OrganizationRepository orgs, UserRepository users, ContactRepository contacts,
                         ContactGroupRepository groups) {
        this.orgs = orgs;
        this.users = users;
        this.contacts = contacts;
        this.groups = groups;
    }

    @GetMapping("/stats")
    public Map<String, Long> stats() {
        Map<String, Long> m = new LinkedHashMap<>();
        m.put("total", orgs.count());
        for (OrgStatus s : OrgStatus.values()) m.put(s.name().toLowerCase(), orgs.countByStatus(s));
        return m;
    }

    @GetMapping("/organizations")
    public List<OrgView> list(@RequestParam(required = false) String status) {
        List<Organization> l = (status == null || status.isBlank())
                ? orgs.findAllByOrderByCreatedAtDesc()
                : orgs.findByStatusOrderByCreatedAtDesc(parse(status));
        return l.stream().map(this::view).toList();
    }

    @PatchMapping("/organizations/{id}/status")
    public OrgView setStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        OrgStatus s = parse(r.status());
        if (s == OrgStatus.PENDING) throw new ApiException(400, "BAD_STATUS", "Cannot set status to Pending");
        Organization o = orgs.findById(id)
                .orElseThrow(() -> new ApiException(404, "NOT_FOUND", "Organization not found"));
        o.setStatus(s);
        return view(orgs.save(o));
    }

    /**
     * Deletes an organization for good: its contacts, groups, employees, Owner login and the organization itself.
     * The email can then be used to sign up again.
     */
    @DeleteMapping("/organizations/{id}")
    @Transactional
    public Map<String, String> delete(@PathVariable Long id) {
        Organization o = orgs.findById(id)
                .orElseThrow(() -> new ApiException(404, "NOT_FOUND", "Organization not found"));
        contacts.deleteByOrganizationId(id);   // contacts first (they point to groups)
        groups.deleteByOrganizationId(id);
        users.deleteByOrganizationId(id);
        orgs.delete(o);
        return Map.of("message", "Deleted");
    }

    private OrgStatus parse(String s) {
        try {
            return OrgStatus.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "BAD_STATUS", "Invalid status: " + s);
        }
    }

    private OrgView view(Organization o) {
        AppUser owner = users.findFirstByOrganizationIdAndRole(o.getId(), Role.OWNER).orElse(null);
        return new OrgView(o.getId(), o.getName(), o.getType(), o.getStatus().name(),
                owner == null ? "" : owner.getName(), owner == null ? "" : owner.getEmail(),
                owner == null ? "" : owner.getPhone(), o.getCreatedAt(), contacts.countByOrganizationId(o.getId()));
    }
}
