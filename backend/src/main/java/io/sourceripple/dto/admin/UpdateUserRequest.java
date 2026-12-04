package io.sourceripple.dto.admin;

import jakarta.validation.constraints.NotNull;

public record UpdateUserRequest(@NotNull Boolean enabled) {}
