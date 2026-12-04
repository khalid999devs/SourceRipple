package io.sourceripple.unit.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import io.sourceripple.exception.ForbiddenException;
import io.sourceripple.exception.NotFoundException;
import io.sourceripple.repository.ChangeEventRepository;
import io.sourceripple.repository.DependencyRepository;
import io.sourceripple.repository.ImpactRepository;
import io.sourceripple.repository.OrganizationRepository;
import io.sourceripple.repository.ProjectRepository;
import io.sourceripple.repository.WatchRepository;
import io.sourceripple.repository.WebhookEndpointRepository;
import io.sourceripple.security.AccessPolicy;
import io.sourceripple.security.AuthenticatedUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class AccessPolicyTest {

    private static final UUID ORGANIZATION = UUID.randomUUID();
    private static final UUID PROJECT = UUID.randomUUID();
    private static final UUID USER = UUID.randomUUID();

    @Mock
    private OrganizationRepository organizations;

    @Mock
    private ProjectRepository projects;

    @Mock
    private WatchRepository watches;

    @Mock
    private DependencyRepository dependencies;

    @Mock
    private ChangeEventRepository changes;

    @Mock
    private ImpactRepository impacts;

    @Mock
    private WebhookEndpointRepository webhooks;

    private AccessPolicy access;

    @BeforeEach
    void setUp() {
        access = new AccessPolicy(organizations, projects, watches, dependencies, changes, impacts, webhooks);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void nonMemberGetsNotFound() {
        signInAs("ROLE_MAINTAINER");
        when(projects.findOrganizationIdById(PROJECT)).thenReturn(Optional.of(ORGANIZATION));
        when(organizations.existsByIdAndMembersId(ORGANIZATION, USER)).thenReturn(false);

        assertThatThrownBy(() -> access.requireProjectMember(PROJECT)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> access.requireProjectWriter(PROJECT)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> access.requireMember(ORGANIZATION)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void memberWithoutTheRoleGetsForbidden() {
        signInAs("ROLE_REVIEWER");
        when(projects.findOrganizationIdById(PROJECT)).thenReturn(Optional.of(ORGANIZATION));
        when(organizations.existsByIdAndMembersId(ORGANIZATION, USER)).thenReturn(true);

        assertThatCode(() -> access.requireProjectMember(PROJECT)).doesNotThrowAnyException();
        assertThatThrownBy(() -> access.requireProjectWriter(PROJECT)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void memberWithTheRolePasses() {
        signInAs("ROLE_MAINTAINER");
        when(projects.findOrganizationIdById(PROJECT)).thenReturn(Optional.of(ORGANIZATION));
        when(organizations.existsByIdAndMembersId(ORGANIZATION, USER)).thenReturn(true);

        assertThatCode(() -> access.requireProjectWriter(PROJECT)).doesNotThrowAnyException();
        assertThat(access.canWriteProject(PROJECT)).isTrue();
    }

    private static void signInAs(String authority) {
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(authority));
        AuthenticatedUser user = new AuthenticatedUser(USER, "user@example.com", null, true, authorities);
        SecurityContextHolder.getContext()
                .setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, authorities));
    }
}
