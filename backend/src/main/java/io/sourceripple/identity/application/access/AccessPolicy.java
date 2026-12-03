package io.sourceripple.identity.application.access;

import io.sourceripple.identity.domain.RoleName;
import io.sourceripple.shared.api.error.status.ForbiddenException;
import io.sourceripple.shared.api.error.status.NotFoundException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component("access")
public class AccessPolicy {

    private final MembershipLookup memberships;
    private final Map<ResourceType, OrganizationResolver> resolvers = new EnumMap<>(ResourceType.class);

    public AccessPolicy(MembershipLookup memberships, List<OrganizationResolver> organizationResolvers) {
        this.memberships = memberships;
        organizationResolvers.forEach(resolver -> resolvers.put(resolver.resourceType(), resolver));
    }

    public void requireMember(UUID organizationId) {
        requireMembership(organizationId, peopleOnly(currentUser()));
    }

    public void requireOwner(UUID organizationId) {
        AuthenticatedUser user = peopleOnly(currentUser());
        requireMembership(organizationId, user);
        if (!memberships.isOwner(organizationId, user.getId())) {
            throw new ForbiddenException("Only the organization owner can do this.");
        }
    }

    public void requireProjectMember(UUID projectId) {
        require(ResourceType.PROJECT, projectId);
    }

    public void requireWatchMember(UUID watchId) {
        require(ResourceType.WATCH, watchId);
    }

    public void requireDependencyMember(UUID dependencyId) {
        require(ResourceType.DEPENDENCY, dependencyId);
    }

    public void requireChangeMember(UUID changeId) {
        require(ResourceType.CHANGE, changeId);
    }

    public void requireImpactMember(UUID impactId) {
        require(ResourceType.IMPACT, impactId);
    }

    public void requireWebhookMember(UUID webhookId) {
        require(ResourceType.WEBHOOK, webhookId);
    }

    public void requireProjectWriter(UUID projectId) {
        require(ResourceType.PROJECT, projectId);
        requireRole(currentUser(), RoleName.MAINTAINER);
    }

    public boolean canWriteProject(UUID projectId) {
        requireProjectWriter(projectId);
        return true;
    }

    public UUID resolve(ResourceType type, UUID resourceId) {
        OrganizationResolver resolver = resolvers.get(type);
        if (resolver == null || resourceId == null) {
            throw notFound();
        }
        return resolver.organizationOf(resourceId).orElseThrow(AccessPolicy::notFound);
    }

    /** The project an API key is limited to; empty for people signed in with a session. */
    public Optional<UUID> keyProject() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof ApiKeyPrincipal key
                ? Optional.of(key.projectId()) : Optional.empty();
    }

    private void require(ResourceType type, UUID resourceId) {
        AuthenticatedUser user = currentUser();
        if (user instanceof ApiKeyPrincipal key) {
            OrganizationResolver resolver = resolvers.get(type);
            if (resolver == null || resourceId == null || !resolver.belongsToProject(resourceId, key.projectId())) {
                throw notFound();
            }
            return;
        }
        requireMembership(resolve(type, resourceId), user);
    }

    /** Organizations and members are never reachable with a project key. */
    private static AuthenticatedUser peopleOnly(AuthenticatedUser user) {
        if (user instanceof ApiKeyPrincipal) {
            throw notFound();
        }
        return user;
    }

    private void requireMembership(UUID organizationId, AuthenticatedUser user) {
        if (organizationId == null || !memberships.isMember(organizationId, user.getId())) {
            throw notFound();
        }
    }

    private static void requireRole(AuthenticatedUser user, RoleName role) {
        if (!user.hasRole(role)) {
            throw new ForbiddenException("This action requires the " + role + " role.");
        }
    }

    private static AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new InsufficientAuthenticationException("Authentication is required.");
        }
        return user;
    }

    private static NotFoundException notFound() {
        return new NotFoundException("The resource was not found.");
    }
}
