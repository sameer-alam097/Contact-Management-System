package com.cms.backend.config;

import com.cms.backend.model.AppUser;
import com.cms.backend.model.Role;
import com.cms.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the CMS Team account on first start. */
@Component
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder enc;
    @Value("${app.cms.name}") private String name;
    @Value("${app.cms.email}") private String email;
    @Value("${app.cms.password}") private String password;

    public DataSeeder(UserRepository users, PasswordEncoder enc) {
        this.users = users;
        this.enc = enc;
    }

    @Override
    public void run(String... args) {
        if (users.existsByRole(Role.CMS_TEAM)) return;
        AppUser u = new AppUser();
        u.setName(name);
        u.setEmail(email.toLowerCase());
        u.setPasswordHash(enc.encode(password));
        u.setRole(Role.CMS_TEAM);
        users.save(u);
        System.out.println(">>> Admin account created: " + email + "  (please change the password soon)");
    }
}
