package io.sourceripple.dto.admin;

import io.sourceripple.entity.enums.RoleName;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record ReplaceRolesRequest(@NotEmpty Set<@NotNull RoleName> roles) {}
