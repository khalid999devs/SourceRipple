package io.sourceripple.dto.auth;

import java.util.UUID;

public record MeOrganization(UUID id, String name, boolean owner) {}
