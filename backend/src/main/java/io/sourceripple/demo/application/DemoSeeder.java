package io.sourceripple.demo.application;

import io.sourceripple.demo.application.seed.DemoAccounts;
import io.sourceripple.demo.application.seed.DemoWorkspace;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.status.ConflictException;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.api.dto.watch.CreateWatchRequest;
import io.sourceripple.source.application.watch.WatchService;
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

    public DemoSeeder(DemoAccounts accounts, DemoWorkspace workspace, WatchService watches,
            SourceRippleProperties properties) {
        this.accounts = accounts;
        this.workspace = workspace;
        this.watches = watches;
        this.properties = properties;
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
            watch(projects.ecommerce(), principal.getId(), payments, WatchMode.SECTIONS, List.of("payments/parameters"));
            watch(projects.mobileCheckout(), principal.getId(), payments, WatchMode.WHOLE_PAGE, List.of());
            watch(projects.fitness(), principal.getId(), base + "/demo/vendor/nutrition", WatchMode.WHOLE_PAGE, List.of());
        } catch (RuntimeException failure) {
            log.warn("Demo seeding stopped ({})", failure.getClass().getSimpleName());
        } finally {
            SecurityContextHolder.setContext(before);
        }
    }

    private void watch(UUID project, UUID maintainer, String url, WatchMode mode, List<String> keys) {
        try {
            watches.create(project, new CreateWatchRequest(url, null, mode, keys, null, true), maintainer);
        } catch (ConflictException conflict) {
            if (conflict.code() != ErrorCode.DUPLICATE_WATCH) {
                throw conflict;
            }
        }
    }
}
