package io.sourceripple.demo.application.seed;

import io.sourceripple.identity.application.access.AuthenticatedUser;
import io.sourceripple.identity.domain.RoleName;
import io.sourceripple.identity.domain.RoleRepository;
import io.sourceripple.identity.domain.User;
import io.sourceripple.identity.domain.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoAccounts {

    public static final String MAINTAINER_EMAIL = "maintainer@demo.local";
    public static final String REVIEWER_EMAIL = "reviewer@demo.local";

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public DemoAccounts(UserRepository users, RoleRepository roles, PasswordEncoder passwords, JdbcTemplate jdbc,
            Clock clock) {
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Transactional
    public Accounts prepare(String password) {
        jdbc.queryForObject("select 1 from pg_advisory_xact_lock(198080101::bigint)", Integer.class);
        User maintainer = ensure(MAINTAINER_EMAIL, "Demo Maintainer", RoleName.MAINTAINER, password);
        User reviewer = ensure(REVIEWER_EMAIL, "Demo Reviewer", RoleName.REVIEWER, password);
        var principal = new AuthenticatedUser(maintainer.getId(), maintainer.getEmail(), null, true,
                AuthenticatedUser.authoritiesOf(maintainer.roleNames()));
        return new Accounts(principal, reviewer.getId());
    }

    private User ensure(String email, String name, RoleName role, String password) {
        User existing = users.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null) {
            if (!existing.isEnabled() || !existing.roleNames().contains(role)
                    || !passwords.matches(password, existing.getPasswordHash())) {
                throw new IllegalStateException("A reserved demo account cannot be used.");
            }
            return existing;
        }
        User created = new User(email, passwords.encode(password), name, clock.instant());
        created.addRole(roles.findByName(role).orElseThrow());
        return users.save(created);
    }

    public record Accounts(AuthenticatedUser maintainer, UUID reviewerId) {}
}
