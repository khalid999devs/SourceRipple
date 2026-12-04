package io.sourceripple.dto.watch;

import io.sourceripple.entity.enums.WatchMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateWatchRequest(
        @NotBlank @Size(max = 2048) String url,
        @Size(max = 200) String name,
        @NotNull WatchMode mode,
        List<@NotBlank @Size(max = 500) String> sectionKeys,
        Integer intervalHours,
        Boolean notifyOnChange) {}
