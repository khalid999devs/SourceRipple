package io.sourceripple.security;

import io.sourceripple.entity.enums.RoleName;
import java.util.Optional;
import java.util.Set;

/** The session of the request being handled, if there is one. */
public interface CurrentSession {

    Optional<String> id();

    void refreshRoles(Set<RoleName> roles);
}
