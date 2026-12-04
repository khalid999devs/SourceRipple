package io.sourceripple.repository;

import io.sourceripple.entity.Organization;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {

    boolean existsByIdAndMembersId(UUID organizationId, UUID userId);

    boolean existsByIdAndOwnerId(UUID organizationId, UUID userId);

    long countByOwnerId(UUID ownerId);

    @Query("select m.id from Organization o join o.members m where o.id = :organizationId order by m.id")
    List<UUID> findMemberIds(UUID organizationId);

    Page<Organization> findByMembersId(UUID userId, Pageable pageable);

    List<Organization> findByMembersIdOrderByNameAsc(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Organization o where o.id = :organizationId")
    Optional<Organization> findByIdForUpdate(UUID organizationId);

    @Query(
            value = """
                    select u.id as userId, u.email as email, u.display_name as displayName, m.added_at as addedAt,
                        (select string_agg(r.name, ',' order by r.name)
                         from user_roles ur join roles r on r.id = ur.role_id
                         where ur.user_id = u.id) as roles
                    from organization_members m join users u on u.id = m.user_id
                    where m.organization_id = :organizationId
                    order by m.added_at, u.email
                    """,
            countQuery = "select count(*) from organization_members where organization_id = :organizationId",
            nativeQuery = true)
    Page<MemberRow> findMembers(UUID organizationId, Pageable pageable);

    @Query(
            value = """
                    select u.id as userId, u.email as email, u.display_name as displayName, m.added_at as addedAt,
                        (select string_agg(r.name, ',' order by r.name)
                         from user_roles ur join roles r on r.id = ur.role_id
                         where ur.user_id = u.id) as roles
                    from organization_members m join users u on u.id = m.user_id
                    where m.organization_id = :organizationId and m.user_id = :userId
                    """,
            nativeQuery = true)
    Optional<MemberRow> findMember(UUID organizationId, UUID userId);

    interface MemberRow {
        UUID getUserId();
        String getEmail();
        String getDisplayName();
        Instant getAddedAt();

        // Role names joined with commas, or null when the user has no role.
        String getRoles();
    }
}
