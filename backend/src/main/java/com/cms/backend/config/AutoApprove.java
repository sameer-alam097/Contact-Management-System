package com.cms.backend.config;

import com.cms.backend.model.OrgStatus;
import com.cms.backend.model.Organization;
import com.cms.backend.repository.OrganizationRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

/** Approves PENDING organizations once their auto-approve time has passed. Rejected or blocked ones are never touched. */
@Component
public class AutoApprove {
    private final OrganizationRepository orgs;

    public AutoApprove(OrganizationRepository orgs) {
        this.orgs = orgs;
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void approveDue() {
        for (Organization o : orgs.findByStatusAndAutoApproveAtBefore(OrgStatus.PENDING, LocalDateTime.now())) {
            o.setStatus(OrgStatus.APPROVED);
            orgs.save(o);
        }
    }
}
