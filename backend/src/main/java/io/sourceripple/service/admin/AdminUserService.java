package io.sourceripple.service.admin;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.admin.AdminUserResponse;
import io.sourceripple.dto.admin.ReplaceRolesRequest;
import io.sourceripple.dto.admin.UpdateUserRequest;
import io.sourceripple.entity.Role;
import io.sourceripple.entity.User;
import io.sourceripple.entity.enums.RoleName;
import io.sourceripple.exception.BadRequestException;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.exception.NotFoundException;
import io.sourceripple.repository.RoleRepository;
import io.sourceripple.repository.UserRepository;
import io.sourceripple.security.CurrentSession;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final FindByIndexNameSessionRepository<? extends Session> sessions;
    private final CurrentSession currentSession;

    public AdminUserService(
            UserRepository users,
            RoleRepository roles,
            FindByIndexNameSessionRepository<? extends Session> sessions,
            CurrentSession currentSession) {
        this.users = users;
        this.roles = roles;
        this.sessions = sessions;
        this.currentSession = currentSession;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> list(String query, int page, int size) {
        Pageable request = PageResponse.request(page, size, Sort.by("createdAt", "id"));
        Page<User> result = StringUtils.hasText(query)
                ? users.search(query.trim(), request)
                : users.findAll(request);

        return PageResponse.from(result, AdminUserResponse::from);
    }

    @Transactional
    public AdminUserResponse update(UUID userId, UpdateUserRequest request) {
        User user = find(userId);
        boolean enabled = request.enabled();

        if (!enabled && user.isEnabled() && isAdmin(user)) {
            requireAnotherEnabledAdmin();
        }

        user.setEnabled(enabled);
        if (!enabled) {
            endSessions(user);
        }

        return AdminUserResponse.from(user);
    }

    @Transactional
    public AdminUserResponse replaceRoles(UUID userId, ReplaceRolesRequest request, UUID actingUserId) {
        User user = find(userId);
        Set<RoleName> roleNames = request.roles();
        boolean removesAdmin = isAdmin(user) && !roleNames.contains(RoleName.ADMIN);

        if (removesAdmin && userId.equals(actingUserId)) {
            throw new BadRequestException(ErrorCode.ROLE_NOT_ALLOWED, "You cannot remove your own ADMIN role.");
        }
        if (removesAdmin && user.isEnabled()) {
            requireAnotherEnabledAdmin();
        }

        Set<Role> newRoles = roleNames.stream()
                .map(name -> roles.findByName(name).orElseThrow())
                .collect(Collectors.toSet());
        user.replaceRoles(newRoles);

        // Roles are cached in the session, so old sessions would keep the old roles.
        if (userId.equals(actingUserId)) {
            endSessionsExcept(user, currentSession.id().orElse(null));
            currentSession.refreshRoles(roleNames);
        } else {
            endSessions(user);
        }

        return AdminUserResponse.from(user);
    }

    private User find(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new NotFoundException("The user was not found."));
    }

    private void requireAnotherEnabledAdmin() {
        // Locking every enabled admin row stops two parallel changes from both passing this check.
        if (users.findEnabledWithRoleForUpdate(RoleName.ADMIN).size() <= 1) {
            throw new BadRequestException(ErrorCode.ROLE_NOT_ALLOWED, "At least one enabled ADMIN must remain.");
        }
    }

    private void endSessions(User user) {
        endSessionsExcept(user, null);
    }

    private void endSessionsExcept(User user, String keptSessionId) {
        sessions.findByPrincipalName(user.getEmail()).keySet().stream()
                .filter(sessionId -> !sessionId.equals(keptSessionId))
                .forEach(sessions::deleteById);
    }

    private static boolean isAdmin(User user) {
        return user.getRoles().stream().anyMatch(role -> role.getName() == RoleName.ADMIN);
    }
}
