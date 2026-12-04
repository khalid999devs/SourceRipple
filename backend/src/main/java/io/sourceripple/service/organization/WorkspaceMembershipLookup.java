package io.sourceripple.service.organization;

import io.sourceripple.repository.OrganizationRepository;
import io.sourceripple.security.MembershipLookup;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class WorkspaceMembershipLookup implements MembershipLookup {

    private final OrganizationRepository organizations;

    public WorkspaceMembershipLookup(OrganizationRepository organizations) {
        this.organizations = organizations;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isMember(UUID organizationId, UUID userId) {
        return organizations.existsByIdAndMembersId(organizationId, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOwner(UUID organizationId, UUID userId) {
        return organizations.existsByIdAndOwnerId(organizationId, userId);
    }

    @Transactional(readOnly = true)
    public List<UUID> memberIds(UUID organizationId) {
        return organizations.findMemberIds(organizationId);
    }
}
