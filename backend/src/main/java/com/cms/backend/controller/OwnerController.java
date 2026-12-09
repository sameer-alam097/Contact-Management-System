package com.cms.backend.controller;

import com.cms.backend.dto.Dtos.*;
import com.cms.backend.exception.ApiException;
import com.cms.backend.model.*;
import com.cms.backend.repository.ContactGroupRepository;
import com.cms.backend.repository.ContactRepository;
import com.cms.backend.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Owner area: contacts, groups and team members of ONE organization.
 * Every query is filtered by the organization of the logged-in user, so one
 * organization can never see or change another organization's data.
 * Contacts and groups: Organization Owner account + employees. Employee management: Organization Owner account only.
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerController {
    private static final Pattern PHONE = Pattern.compile("^[0-9 +\\-]{7,15}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MAX_IMPORT = 2000;

    private final UserRepository users;
    private final ContactRepository contacts;
    private final ContactGroupRepository groups;
    private final PasswordEncoder enc;

    public OwnerController(UserRepository users, ContactRepository contacts,
                           ContactGroupRepository groups, PasswordEncoder enc) {
        this.users = users;
        this.contacts = contacts;
        this.groups = groups;
        this.enc = enc;
    }

    // ------------------------------------------------------------------ access

    /** Loads the logged-in user and re-checks that the user and organization are still allowed in. */
    private AppUser me(HttpServletRequest req, boolean ownerOnly) {
        AppUser u = users.findById((Long) req.getAttribute("userId"))
                .orElseThrow(() -> new ApiException(401, "BAD_TOKEN", "Please log in again"));
        if (u.getRole() == Role.CMS_TEAM || u.getOrganization() == null)
            throw new ApiException(403, "FORBIDDEN", "This is only for organization users");
        if (u.getStatus() == UserStatus.BLOCKED)
            throw new ApiException(403, "USER_BLOCKED", "Your account is blocked. Please contact your Organization Owner account.");
        if (u.getOrganization().getStatus() != OrgStatus.APPROVED)
            throw new ApiException(403, "ORG_BLOCKED", "Your organization is not active. Please contact Admin.");
        if (ownerOnly && u.getRole() != Role.OWNER)
            throw new ApiException(403, "FORBIDDEN", "Only the Organization Owner account can do this");
        return u;
    }

    private static Long orgId(AppUser u) { return u.getOrganization().getId(); }

    private static String t(String s) { return s == null ? "" : s.trim(); }

    private static ApiException bad(String msg) { return new ApiException(400, "VALIDATION", msg); }

    // ---------------------------------------------------------------- contacts

    @GetMapping("/contacts")
    public List<ContactView> listContacts(HttpServletRequest req) {
        AppUser u = me(req, false);
        return contacts.findByOrganizationIdOrderByNameAsc(orgId(u)).stream().map(OwnerController::contactView).toList();
    }

    @PostMapping("/contacts")
    @Transactional
    public ContactView addContact(HttpServletRequest req, @RequestBody ContactReq r) {
        AppUser u = me(req, false);
        Contact c = new Contact();
        c.setOrganizationId(orgId(u));
        fill(c, r, orgId(u), true, false);
        return contactView(contacts.save(c));
    }

    @PutMapping("/contacts/{id}")
    @Transactional
    public ContactView updateContact(HttpServletRequest req, @PathVariable Long id, @RequestBody ContactReq r) {
        AppUser u = me(req, false);
        Contact c = contacts.findByIdAndOrganizationId(id, orgId(u))
                .orElseThrow(() -> new ApiException(404, "NOT_FOUND", "Contact not found"));
        fill(c, r, orgId(u), true, false);
        return contactView(contacts.save(c));
    }

    @DeleteMapping("/contacts/{id}")
    @Transactional
    public Map<String, String> deleteContact(HttpServletRequest req, @PathVariable Long id) {
        AppUser u = me(req, false);
        Contact c = contacts.findByIdAndOrganizationId(id, orgId(u))
                .orElseThrow(() -> new ApiException(404, "NOT_FOUND", "Contact not found"));
        contacts.delete(c);
        return Map.of("message", "Deleted");
    }

    /** CSV import: the browser parses the file and sends the rows. Bad rows are skipped, groups are created on demand. */
    @PostMapping("/contacts/import")
    @Transactional
    public Map<String, Integer> importContacts(HttpServletRequest req, @RequestBody ImportRequest r) {
        AppUser u = me(req, false);
        List<ContactReq> rows = r == null || r.contacts() == null ? List.of() : r.contacts();
        if (rows.size() > MAX_IMPORT) throw bad("You can import at most " + MAX_IMPORT + " contacts at a time");
        int ok = 0, skipped = 0;
        for (ContactReq row : rows) {
            try {
                Contact c = new Contact();
                c.setOrganizationId(orgId(u));
                fill(c, row, orgId(u), false, true);
                contacts.save(c);
                ok++;
            } catch (ApiException e) {
                skipped++;
            }
        }
        return Map.of("imported", ok, "skipped", skipped);
    }

    /**
     * Validates the request and copies it onto the contact.
     * @param needOne        require a phone or an email (the single-contact form does; CSV import does not)
     * @param createGroup    create the group if it does not exist yet (CSV import)
     */
    private void fill(Contact c, ContactReq r, Long orgId, boolean needOne, boolean createGroup) {
        if (r == null) throw bad("Invalid data");
        String name = t(r.name()), phone = t(r.phone()), email = t(r.email());
        String address = t(r.address()), notes = t(r.notes());
        if (name.isEmpty()) throw bad("Please enter a name.");
        if (name.length() > 80) throw bad("Name is too long (max 80 characters).");
        if (needOne && phone.isEmpty() && email.isEmpty()) throw bad("Enter a phone number or an email.");
        if (!phone.isEmpty() && !PHONE.matcher(phone).matches()) throw bad("Enter a valid phone number.");
        if (!email.isEmpty() && (email.length() > 150 || !EMAIL.matcher(email).matches())) throw bad("Enter a valid email.");
        if (address.length() > 255) throw bad("Address is too long (max 255 characters).");
        if (notes.length() > 1000) throw bad("Notes are too long (max 1000 characters).");
        c.setName(name);
        c.setPhone(phone.isEmpty() ? null : phone);
        c.setEmail(email.isEmpty() ? null : email);
        c.setAddress(address.isEmpty() ? null : address);
        c.setNotes(notes.isEmpty() ? null : notes);
        c.setContactGroup(findGroup(orgId, t(r.group()), createGroup));
    }

    private ContactGroup findGroup(Long orgId, String name, boolean create) {
        if (name.isEmpty()) return null;
        if (name.length() > 30) throw bad("Group name is too long (max 30 characters).");
        var found = groups.findByOrganizationIdAndNameIgnoreCase(orgId, name);
        if (found.isPresent()) return found.get();
        if (!create) throw bad("Group not found: " + name);
        ContactGroup g = new ContactGroup();
        g.setOrganizationId(orgId);
        g.setName(name);
        return groups.save(g);
    }

    private static ContactView contactView(Contact c) {
        return new ContactView(c.getId(), c.getName(), nz(c.getPhone()), nz(c.getEmail()),
                c.getContactGroup() == null ? "" : c.getContactGroup().getName(), nz(c.getAddress()), nz(c.getNotes()));
    }

    private static String nz(String s) { return s == null ? "" : s; }

    // ------------------------------------------------------------------ groups

    @GetMapping("/groups")
    public List<GroupView> listGroups(HttpServletRequest req) {
        AppUser u = me(req, false);
        return groups.findByOrganizationIdOrderByNameAsc(orgId(u)).stream()
                .map(g -> new GroupView(g.getId(), g.getName(), contacts.countByContactGroupId(g.getId()))).toList();
    }

    @PostMapping("/groups")
    @Transactional
    public GroupView addGroup(HttpServletRequest req, @RequestBody GroupReq r) {
        AppUser u = me(req, false);
        String name = r == null ? "" : t(r.name());
        if (name.isEmpty()) throw bad("Please enter a group name.");
        if (name.length() > 30) throw bad("Group name is too long (max 30 characters).");
        if (groups.findByOrganizationIdAndNameIgnoreCase(orgId(u), name).isPresent())
            throw new ApiException(409, "GROUP_EXISTS", "This group already exists.");
        ContactGroup g = new ContactGroup();
        g.setOrganizationId(orgId(u));
        g.setName(name);
        g = groups.save(g);
        return new GroupView(g.getId(), g.getName(), 0);
    }

    /** Deleting a group keeps its contacts; they just lose the group. */
    @DeleteMapping("/groups/{id}")
    @Transactional
    public Map<String, String> deleteGroup(HttpServletRequest req, @PathVariable Long id) {
        AppUser u = me(req, false);
        ContactGroup g = groups.findByIdAndOrganizationId(id, orgId(u))
                .orElseThrow(() -> new ApiException(404, "NOT_FOUND", "Group not found"));
        contacts.clearGroup(g.getId());
        groups.delete(g);
        return Map.of("message", "Deleted");
    }

    // -------------------------------------------------------------------- team

    @GetMapping("/team")
    public List<MemberView> listTeam(HttpServletRequest req) {
        AppUser u = me(req, true);
        return users.findByOrganizationIdAndRoleOrderByNameAsc(orgId(u), Role.MEMBER).stream()
                .map(OwnerController::memberView).toList();
    }

    @PostMapping("/team")
    @Transactional
    public MemberView addMember(HttpServletRequest req, @RequestBody MemberReq r) {
        AppUser owner = me(req, true);
        if (r == null) throw bad("Invalid data");
        String name = t(r.name()), email = t(r.email()).toLowerCase(), title = t(r.role());
        if (name.isEmpty()) throw bad("Please enter a name.");
        if (name.length() > 100) throw bad("Name is too long (max 100 characters).");
        if (!EMAIL.matcher(email).matches() || email.length() > 150) throw bad("Enter a valid email.");
        if (!title.equals("Manager") && !title.equals("Employee")) throw bad("Role must be Manager or Employee.");
        if (r.password() == null || r.password().length() < 8) throw bad("Password must be at least 8 characters.");
        if (users.existsByEmail(email)) throw new ApiException(409, "EMAIL_EXISTS", "This email is already added.");

        AppUser m = new AppUser();
        m.setName(name);
        m.setEmail(email);
        m.setPasswordHash(enc.encode(r.password()));
        m.setRole(Role.MEMBER);
        m.setMemberTitle(title);
        m.setOrganization(owner.getOrganization());
        return memberView(users.save(m));
    }

    @PatchMapping("/team/{id}/status")
    @Transactional
    public MemberView setMemberStatus(HttpServletRequest req, @PathVariable Long id, @RequestBody Map<String, String> body) {
        AppUser owner = me(req, true);
        AppUser m = member(id, owner);
        String s = body == null ? "" : t(body.get("status")).toUpperCase();
        if (!s.equals("ACTIVE") && !s.equals("BLOCKED")) throw bad("Status must be ACTIVE or BLOCKED.");
        m.setStatus(UserStatus.valueOf(s));
        return memberView(users.save(m));
    }

    @DeleteMapping("/team/{id}")
    @Transactional
    public Map<String, String> removeMember(HttpServletRequest req, @PathVariable Long id) {
        AppUser owner = me(req, true);
        users.delete(member(id, owner));
        return Map.of("message", "Removed");
    }

    private AppUser member(Long id, AppUser owner) {
        AppUser m = users.findByIdAndOrganizationId(id, orgId(owner))
                .orElseThrow(() -> new ApiException(404, "NOT_FOUND", "Employee not found"));
        if (m.getRole() != Role.MEMBER) throw new ApiException(403, "FORBIDDEN", "You cannot change this user");
        return m;
    }

    private static MemberView memberView(AppUser m) {
        return new MemberView(m.getId(), m.getName(), m.getEmail(),
                m.getMemberTitle() == null ? "Employee" : m.getMemberTitle(), m.getStatus().name());
    }
}
