package io.sourceripple.dto.admin;

import io.sourceripple.entity.enums.RoleName;
import io.sourceripple.service.admin.UserAccount;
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

    public static AdminUserResponse from(UserAccount account) {
        return new AdminUserResponse(
                account.id(),
                account.email(),
                account.displayName(),
                account.enabled(),
                account.roles(),
                account.createdAt(),
                account.lastLoginAt());
    }
}
