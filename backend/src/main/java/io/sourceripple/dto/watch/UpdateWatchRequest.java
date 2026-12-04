package io.sourceripple.dto.watch;

import io.sourceripple.entity.enums.WatchMode;
import io.sourceripple.entity.enums.WatchStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateWatchRequest(
        @Size(max = 200) String name,
        WatchMode mode,
        List<@NotBlank @Size(max = 500) String> sectionKeys,
        Integer intervalHours,
        Boolean notifyOnChange,
        WatchStatus status) {}
