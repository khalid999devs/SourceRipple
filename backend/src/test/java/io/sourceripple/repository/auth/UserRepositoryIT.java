package io.sourceripple.repository.auth;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.entity.Role;
import io.sourceripple.entity.User;
import io.sourceripple.entity.enums.RoleName;
import io.sourceripple.repository.RoleRepository;
import io.sourceripple.repository.UserRepository;
import io.sourceripple.support.AbstractIntegrationTest;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class UserRepositoryIT extends AbstractIntegrationTest {

    @Autowired
    private UserRepository users;

    @Autowired
    private RoleRepository roles;

    @Test
    void storesUserWithRolesAndFindsItByEmailInAnyCase() {
        String email = uniqueEmail();
        User user = new User(email, "$2a$10$hash", "Ada", Instant.parse("2026-11-20T10:00:00Z"));
        user.addRole(roles.findByName(RoleName.MAINTAINER).orElseThrow());
        users.saveAndFlush(user);

        User found = users.findByEmailIgnoreCase(email.toUpperCase()).orElseThrow();

        assertThat(found.getId()).isNotNull();
        assertThat(found.isEnabled()).isTrue();
        assertThat(found.getRoles()).extracting(Role::getName).containsExactly(RoleName.MAINTAINER);
    }

}
