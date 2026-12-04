package io.sourceripple.dto.organization;

import io.sourceripple.entity.enums.RoleName;
import io.sourceripple.repository.OrganizationRepository.MemberRow;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public record MemberResponse(
        UUID userId, String email, String displayName, List<RoleName> roles, boolean owner, Instant addedAt) {

    public static MemberResponse from(MemberRow row, UUID ownerId) {
        boolean owner = row.getUserId().equals(ownerId);
        return new MemberResponse(
                row.getUserId(), row.getEmail(), row.getDisplayName(), roles(row.getRoles()), owner, row.getAddedAt());
    }

    private static List<RoleName> roles(String names) {
        if (names == null || names.isBlank()) {
            return List.of();
        }

        return Arrays.stream(names.split(",")).map(RoleName::valueOf).toList();
    }
}
