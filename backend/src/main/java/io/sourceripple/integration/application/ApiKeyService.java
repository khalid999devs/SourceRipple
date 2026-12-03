package io.sourceripple.integration.application;

import io.sourceripple.identity.application.access.AccessPolicy;
import io.sourceripple.identity.application.access.ApiKeyPrincipal;
import io.sourceripple.identity.application.access.AuthenticatedUser;
import io.sourceripple.integration.api.dto.ApiKeyResponse;
import io.sourceripple.integration.api.dto.CreateApiKeyRequest;
import io.sourceripple.integration.domain.ApiKey;
import io.sourceripple.integration.domain.ApiKeyRepository;
import io.sourceripple.integration.domain.ApiKeyScope;
import io.sourceripple.shared.api.error.status.NotFoundException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApiKeyService {

    private static final Pattern FORMAT = Pattern.compile("sr_([a-z0-9]{8})_([A-Za-z0-9_-]{43})");
    private static final char[] PREFIX_ALPHABET = "abcdefghijkmnpqrstuvwxyz23456789".toCharArray();

    private final ApiKeyRepository keys;
    private final AccessPolicy access;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public ApiKeyService(ApiKeyRepository keys, AccessPolicy access, Clock clock) {
        this.keys = keys;
        this.access = access;
        this.clock = clock;
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public ApiKeyResponse create(UUID projectId, CreateApiKeyRequest request) {
        access.requireProjectMember(projectId);
        String prefix = prefix();
        byte[] secret = new byte[32];
        random.nextBytes(secret);
        String plain = "sr_" + prefix + "_" + Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        List<ApiKeyScope> scopes = List.copyOf(EnumSet.copyOf(request.scopes()));
        ApiKey key = keys.save(new ApiKey(projectId, request.name().strip(), prefix, hash(plain), scopes,
                currentUserId(), clock.instant()));
        return ApiKeyResponse.from(key, plain);
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional(readOnly = true)
    public List<ApiKeyResponse> list(UUID projectId) {
        access.requireProjectMember(projectId);
        return keys.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .map(key -> ApiKeyResponse.from(key, null)).toList();
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public void revoke(UUID keyId) {
        ApiKey key = keys.findById(keyId).orElseThrow(() -> new NotFoundException("The API key was not found."));
        access.requireProjectMember(key.getProjectId());
        key.revoke(clock.instant());
    }

    /** Resolves a presented key; unknown, malformed and revoked keys all come back empty. */
    @Transactional
    public Optional<ApiKeyPrincipal> authenticate(String presented) {
        if (presented == null || !FORMAT.matcher(presented).matches()) {
            return Optional.empty();
        }
        return keys.findByKeyHash(hash(presented))
                .filter(key -> !key.isRevoked())
                .map(key -> {
                    key.touch(clock.instant());
                    return new ApiKeyPrincipal(key.getId(), key.getProjectId(), key.getCreatedBy(),
                            key.getKeyPrefix(), key.getScopes().stream().map(Enum::name).collect(Collectors.toSet()));
                });
    }

    static String hash(String plain) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(plain.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private String prefix() {
        char[] chars = new char[8];
        for (int i = 0; i < chars.length; i++) {
            chars[i] = PREFIX_ALPHABET[random.nextInt(PREFIX_ALPHABET.length)];
        }
        return new String(chars);
    }

    private static UUID currentUserId() {
        return ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).getId();
    }
}
