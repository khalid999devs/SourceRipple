package io.sourceripple.dto.demo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateDemoFixtureRequest(
        @NotBlank(message = "Version is required.")
        @Pattern(regexp = "v1|v2", message = "Version must be v1 or v2.")
        String version) {}
