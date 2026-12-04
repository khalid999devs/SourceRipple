package io.sourceripple.dto.admin;

import io.sourceripple.entity.User;
import io.sourceripple.entity.enums.RoleName;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminUserResponse(
        UUID id,
        String email,
        String displayName,
        boolean enabled,
        List<RoleName> roles,
        Instant createdAt,
        Instant lastLoginAt) {

    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.isEnabled(),
                user.roleNames(),
                user.getCreatedAt(),
                user.getLastLoginAt());
    }
}
