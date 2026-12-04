package io.sourceripple.service.admin;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.admin.AdminUserResponse;
import io.sourceripple.dto.admin.ReplaceRolesRequest;
import io.sourceripple.dto.admin.UpdateUserRequest;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
public class AdminUserService {

    private final UserAccountService accounts;

    public AdminUserService(UserAccountService accounts) {
        this.accounts = accounts;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<AdminUserResponse> list(String query, int page, int size) {
        return PageResponse.from(
                accounts.search(query, PageResponse.request(page, size, Sort.by("createdAt", "id"))),
                AdminUserResponse::from);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public AdminUserResponse update(UUID userId, UpdateUserRequest request) {
        return AdminUserResponse.from(accounts.setEnabled(userId, request.enabled()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public AdminUserResponse replaceRoles(UUID userId, ReplaceRolesRequest request, UUID actingUserId) {
        return AdminUserResponse.from(accounts.replaceRoles(userId, request.roles(), actingUserId));
    }
}
