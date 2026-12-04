package io.sourceripple.dto.impact;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "Excerpt")
public record ExcerptResponse(String key, String title, String oldText, String newText) {}
