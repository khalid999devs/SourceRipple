package io.sourceripple.demo.application;

import io.sourceripple.demo.application.seed.DemoAccounts;
import io.sourceripple.demo.application.seed.DemoWorkspace;
import io.sourceripple.impact.api.dto.dependency.DependencyRequest;
import io.sourceripple.impact.application.dependency.DependencyService;
import io.sourceripple.impact.domain.model.ObjectType;
import io.sourceripple.notify.api.dto.CreateWebhookRequest;
import io.sourceripple.notify.application.webhook.WebhookEndpointService;
import io.sourceripple.notify.domain.ImpactNotification;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.ApiException;
import io.sourceripple.shared.api.error.status.ConflictException;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.api.dto.watch.CreateWatchRequest;
import io.sourceripple.source.application.watch.WatchService;
import io.sourceripple.source.domain.UrlCanonicalizer;
import io.sourceripple.source.domain.model.WatchMode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoSeeder {

    private static final Logger log = LoggerFactory.getLogger(DemoSeeder.class);
    private final DemoAccounts accounts;
    private final DemoWorkspace workspace;
    private final WatchService watches;
    private final SourceRippleProperties properties;
    private final DependencyService dependencies;
    private final UrlCanonicalizer urls;
    private final WebhookEndpointService webhooks;

    public DemoSeeder(DemoAccounts accounts, DemoWorkspace workspace, WatchService watches,
            SourceRippleProperties properties, DependencyService dependencies, UrlCanonicalizer urls,
            WebhookEndpointService webhooks) {
        this.accounts = accounts;
        this.workspace = workspace;
        this.watches = watches;
        this.properties = properties;
        this.dependencies = dependencies;
        this.urls = urls;
        this.webhooks = webhooks;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seed() {
        String password = properties.demo().userPassword();
        if (password == null || password.isBlank() || password.length() < 10
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            log.warn("Demo seeding requires a usable SOURCERIPPLE_DEMO_USER_PASSWORD.");
            return;
        }

        var before = SecurityContextHolder.getContext();
        try {
            var prepared = accounts.prepare(password);
            var principal = prepared.maintainer();
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    principal, null, principal.getAuthorities()));
            SecurityContextHolder.setContext(context);

            var projects = workspace.prepare(prepared);
            String base = properties.publicBaseUrl().replaceFirst("/+$", "");
            String payments = base + "/demo/vendor/payments";
            String parameters = "payments/parameters";
            UUID ecommerce = watch(projects.ecommerce(), principal.getId(), payments, WatchMode.SECTIONS, List.of(parameters));
            UUID mobile = watch(projects.mobileCheckout(), principal.getId(), payments, WatchMode.WHOLE_PAGE, List.of());
            UUID fitness = watch(projects.fitness(), principal.getId(), base + "/demo/vendor/nutrition", WatchMode.WHOLE_PAGE,
                    List.of());
            dependency(projects.ecommerce(), ecommerce, parameters, ObjectType.SERVICE, "payment-service", "Payment service");
            dependency(projects.mobileCheckout(), mobile, parameters, ObjectType.CODE_COMPONENT, "checkout-module",
                    "Checkout module");
            dependency(projects.fitness(), fitness, null, ObjectType.SERVICE, "workout-planner", "Workout planner");
            webhook(projects.ecommerce(), base + "/demo/receiver");
        } catch (RuntimeException failure) {
            log.warn("Demo seeding stopped ({})", failure.getClass().getSimpleName());
        } finally {
            SecurityContextHolder.setContext(before);
        }
    }

    private UUID watch(UUID project, UUID maintainer, String url, WatchMode mode, List<String> keys) {
        try {
            return watches.create(project, new CreateWatchRequest(url, null, mode, keys, null, true), maintainer).watchId();
        } catch (ConflictException conflict) {
            if (conflict.code() != ErrorCode.DUPLICATE_WATCH) {
                throw conflict;
            }
            String canonical = urls.canonicalize(url).value();
            return watches.list(project, 0, 100).items().stream()
                    .filter(item -> item.canonicalUrl().equals(canonical))
                    .findFirst().orElseThrow().watchId();
        }
    }

    /** The receiver verifies with the same configured secret, so the demo shows a valid signature. */
    private void webhook(UUID project, String url) {
        String secret = properties.demo().webhookSecret();
        if (secret == null || secret.isBlank()) {
            log.warn("The demo webhook needs SOURCERIPPLE_DEMO_WEBHOOK_SECRET.");
            return;
        }
        String canonical = urls.canonicalize(url).value();
        if (webhooks.list(project).stream().noneMatch(endpoint -> endpoint.url().equals(canonical))) {
            webhooks.create(project, new CreateWebhookRequest(url, List.of(ImpactNotification.EVENT_TYPE), secret));
        }
    }

    private void dependency(UUID project, UUID watch, String section, ObjectType type, String externalId, String name) {
        try {
            dependencies.create(project, new DependencyRequest(watch, section, type, externalId, name, null, null, true));
        } catch (ApiException failure) {
            if (failure.code() != ErrorCode.INVALID_TRANSITION && failure.code() != ErrorCode.SECTION_NOT_FOUND) {
                throw failure;
            }
        }
    }
}
