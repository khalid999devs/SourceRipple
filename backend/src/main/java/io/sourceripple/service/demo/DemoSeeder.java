package io.sourceripple.service.demo;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.dto.dependency.DependencyRequest;
import io.sourceripple.dto.organization.AddMemberRequest;
import io.sourceripple.dto.organization.CreateOrganizationRequest;
import io.sourceripple.dto.organization.OrganizationResponse;
import io.sourceripple.dto.project.CreateProjectRequest;
import io.sourceripple.dto.watch.CreateWatchRequest;
import io.sourceripple.dto.webhook.CreateWebhookRequest;
import io.sourceripple.entity.Project;
import io.sourceripple.entity.User;
import io.sourceripple.entity.enums.ObjectType;
import io.sourceripple.entity.enums.RoleName;
import io.sourceripple.entity.enums.WatchMode;
import io.sourceripple.exception.ApiException;
import io.sourceripple.exception.ConflictException;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.repository.OrganizationRepository;
import io.sourceripple.repository.ProjectRepository;
import io.sourceripple.repository.RoleRepository;
import io.sourceripple.repository.UserRepository;
import io.sourceripple.security.AuthenticatedUser;
import io.sourceripple.service.dependency.DependencyService;
import io.sourceripple.service.fetch.UrlCanonicalizer;
import io.sourceripple.service.notification.ImpactNotification;
import io.sourceripple.service.organization.MembershipService;
import io.sourceripple.service.organization.OrganizationService;
import io.sourceripple.service.project.ProjectService;
import io.sourceripple.service.watch.WatchService;
import io.sourceripple.service.webhook.WebhookService;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Creates the demo accounts, organization, projects, watches, dependencies and webhook when the app starts.
 * Every step checks what already exists first, so running it again after a restart changes nothing.
 * The advisory locks stop two app instances from seeding at the same time.
 */
@Component
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoSeeder {

    private static final String MAINTAINER_EMAIL = "maintainer@demo.local";
    private static final String REVIEWER_EMAIL = "reviewer@demo.local";

    private static final String ORGANIZATION_NAME = "Demo Org";
    private static final long ACCOUNTS_LOCK = 198080101L;
    private static final long WORKSPACE_LOCK = 198080102L;

    private static final Logger log = LoggerFactory.getLogger(DemoSeeder.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final OrganizationRepository organizationRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationService organizations;
    private final MembershipService members;
    private final ProjectService projects;
    private final WatchService watches;
    private final DependencyService dependencies;
    private final WebhookService webhooks;
    private final UrlCanonicalizer urls;
    private final PasswordEncoder passwords;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final SourceRippleProperties properties;
    private final Clock clock;

    public DemoSeeder(
            UserRepository users,
            RoleRepository roles,
            OrganizationRepository organizationRepository,
            ProjectRepository projectRepository,
            OrganizationService organizations,
            MembershipService members,
            ProjectService projects,
            WatchService watches,
            DependencyService dependencies,
            WebhookService webhooks,
            UrlCanonicalizer urls,
            PasswordEncoder passwords,
            JdbcTemplate jdbc,
            PlatformTransactionManager transactionManager,
            SourceRippleProperties properties,
            Clock clock) {
        this.users = users;
        this.roles = roles;
        this.organizationRepository = organizationRepository;
        this.projectRepository = projectRepository;
        this.organizations = organizations;
        this.members = members;
        this.projects = projects;
        this.watches = watches;
        this.dependencies = dependencies;
        this.webhooks = webhooks;
        this.urls = urls;
        this.passwords = passwords;
        this.jdbc = jdbc;
        this.transaction = new TransactionTemplate(transactionManager);
        this.properties = properties;
        this.clock = clock;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seed() {
        String password = properties.demo().userPassword();
        if (password == null || password.isBlank() || password.length() < 10
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            log.warn("Demo seeding requires a usable SOURCERIPPLE_DEMO_USER_PASSWORD.");
            return;
        }

        SecurityContext before = SecurityContextHolder.getContext();

        try {
            Accounts accounts = transaction.execute(status -> prepareAccounts(password));
            signInAs(accounts.maintainer());

            Projects demoProjects = transaction.execute(status -> prepareWorkspace(accounts));
            seedProjects(demoProjects, accounts.maintainer().getId());
        } catch (RuntimeException failure) {
            log.warn("Demo seeding stopped ({})", failure.getClass().getSimpleName());
        } finally {
            SecurityContextHolder.setContext(before);
        }
    }

    private Accounts prepareAccounts(String password) {
        lock(ACCOUNTS_LOCK);

        User maintainer = ensureUser(MAINTAINER_EMAIL, "Demo Maintainer", RoleName.MAINTAINER, password);
        User reviewer = ensureUser(REVIEWER_EMAIL, "Demo Reviewer", RoleName.REVIEWER, password);

        AuthenticatedUser principal = new AuthenticatedUser(maintainer.getId(), maintainer.getEmail(), null, true,
                AuthenticatedUser.authoritiesOf(maintainer.roleNames()));
        return new Accounts(principal, reviewer.getId());
    }

    private User ensureUser(String email, String name, RoleName role, String password) {
        User existing = users.findByEmailIgnoreCase(email).orElse(null);

        if (existing != null) {
            boolean usable = existing.isEnabled()
                    && existing.roleNames().contains(role)
                    && passwords.matches(password, existing.getPasswordHash());
            if (!usable) {
                throw new IllegalStateException("A reserved demo account cannot be used.");
            }

            return existing;
        }

        User created = new User(email, passwords.encode(password), name, clock.instant());
        created.addRole(roles.findByName(role).orElseThrow());
        return users.save(created);
    }

    // The services below check the signed in user, so seeding runs as the demo maintainer.
    private static void signInAs(AuthenticatedUser user) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
        SecurityContextHolder.setContext(context);
    }

    private Projects prepareWorkspace(Accounts accounts) {
        lock(WORKSPACE_LOCK);
        UUID maintainerId = accounts.maintainer().getId();

        UUID organizationId = organizations.allOf(maintainerId).stream()
                .filter(organization -> organization.owner() && ORGANIZATION_NAME.equals(organization.name()))
                .map(OrganizationResponse::id)
                .findFirst()
                .orElseGet(() -> organizations.create(new CreateOrganizationRequest(ORGANIZATION_NAME), maintainerId).id());

        if (!organizationRepository.existsByIdAndMembersId(organizationId, accounts.reviewerId())) {
            members.add(organizationId, new AddMemberRequest(REVIEWER_EMAIL));
        }

        return new Projects(
                ensureProject(organizationId, "E-commerce"),
                ensureProject(organizationId, "Mobile Checkout"),
                ensureProject(organizationId, "Fitness App"));
    }

    private UUID ensureProject(UUID organizationId, String name) {
        return projectRepository
                .findFirstByOrganizationIdAndNameAndArchivedAtIsNullOrderByCreatedAt(organizationId, name)
                .map(Project::getId)
                .orElseGet(() -> projects.create(organizationId, new CreateProjectRequest(name, null)).id());
    }

    private void seedProjects(Projects demoProjects, UUID maintainerId) {
        String base = properties.publicBaseUrl().replaceFirst("/+$", "");
        String paymentsUrl = base + "/demo/vendor/payments";
        String nutritionUrl = base + "/demo/vendor/nutrition";
        String parametersSection = "payments/parameters";

        UUID ecommerceWatch = ensureWatch(
                demoProjects.ecommerce(), maintainerId, paymentsUrl, WatchMode.SECTIONS, List.of(parametersSection));
        UUID mobileWatch = ensureWatch(
                demoProjects.mobileCheckout(), maintainerId, paymentsUrl, WatchMode.WHOLE_PAGE, List.of());
        UUID fitnessWatch = ensureWatch(
                demoProjects.fitness(), maintainerId, nutritionUrl, WatchMode.WHOLE_PAGE, List.of());

        ensureDependency(demoProjects.ecommerce(), ecommerceWatch, parametersSection,
                ObjectType.SERVICE, "payment-service", "Payment service");
        ensureDependency(demoProjects.mobileCheckout(), mobileWatch, parametersSection,
                ObjectType.CODE_COMPONENT, "checkout-module", "Checkout module");
        ensureDependency(demoProjects.fitness(), fitnessWatch, null,
                ObjectType.SERVICE, "workout-planner", "Workout planner");

        ensureWebhook(demoProjects.ecommerce(), base + "/demo/receiver");
    }

    private UUID ensureWatch(UUID projectId, UUID maintainerId, String url, WatchMode mode, List<String> sectionKeys) {
        try {
            CreateWatchRequest request = new CreateWatchRequest(url, null, mode, sectionKeys, null, true);
            return watches.create(projectId, request, maintainerId).watchId();
        } catch (ConflictException conflict) {
            if (conflict.code() != ErrorCode.DUPLICATE_WATCH) {
                throw conflict;
            }

            String canonical = urls.canonicalize(url).value();
            return watches.list(projectId, 0, 100).items().stream()
                    .filter(watch -> watch.canonicalUrl().equals(canonical))
                    .findFirst()
                    .orElseThrow()
                    .watchId();
        }
    }

    private void ensureDependency(
            UUID projectId, UUID watchId, String sectionKey, ObjectType type, String externalId, String name) {
        try {
            dependencies.create(projectId,
                    new DependencyRequest(watchId, sectionKey, type, externalId, name, null, null, true));
        } catch (ApiException failure) {
            // These codes mean the dependency already exists, or its section is not in the latest version.
            if (failure.code() != ErrorCode.INVALID_TRANSITION && failure.code() != ErrorCode.SECTION_NOT_FOUND) {
                throw failure;
            }
        }
    }

    // The receiver checks signatures with the same secret, so the demo shows a valid signature.
    private void ensureWebhook(UUID projectId, String url) {
        String secret = properties.demo().webhookSecret();
        if (secret == null || secret.isBlank()) {
            log.warn("The demo webhook needs SOURCERIPPLE_DEMO_WEBHOOK_SECRET.");
            return;
        }

        String canonical = urls.canonicalize(url).value();
        boolean exists = webhooks.list(projectId).stream().anyMatch(endpoint -> endpoint.url().equals(canonical));
        if (!exists) {
            webhooks.create(projectId, new CreateWebhookRequest(url, List.of(ImpactNotification.EVENT_TYPE), secret, null));
        }
    }

    private void lock(long key) {
        jdbc.queryForObject("select 1 from pg_advisory_xact_lock(?::bigint)", Integer.class, key);
    }

    private record Accounts(AuthenticatedUser maintainer, UUID reviewerId) {}

    private record Projects(UUID ecommerce, UUID mobileCheckout, UUID fitness) {}
}
