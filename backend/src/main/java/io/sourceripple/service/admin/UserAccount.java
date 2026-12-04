package io.sourceripple.service.admin;

import io.sourceripple.entity.User;
import io.sourceripple.entity.enums.RoleName;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserAccount(
        UUID id,
        String email,
        String displayName,
        boolean enabled,
        List<RoleName> roles,
        Instant createdAt,
        Instant lastLoginAt) {

    static UserAccount from(User user) {
        return new UserAccount(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.isEnabled(),
                user.roleNames(),
                user.getCreatedAt(),
                user.getLastLoginAt());
    }
}
