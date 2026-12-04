package io.sourceripple.dto.watch;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "Section")
public record SectionResponse(String key, String title, String text) {}
