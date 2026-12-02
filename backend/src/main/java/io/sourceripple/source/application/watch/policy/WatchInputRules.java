package io.sourceripple.source.application.watch.policy;

import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.status.BadRequestException;
import io.sourceripple.shared.api.error.status.UnprocessableException;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.domain.model.WatchMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class WatchInputRules {

    private final SourceRippleProperties.Watches settings;

    public WatchInputRules(SourceRippleProperties properties) {
        settings = properties.watches();
    }

    public int interval(Integer requested) {
        int hours = requested == null ? settings.defaultIntervalHours() : requested;
        if (hours < settings.minIntervalHours()) {
            throw new UnprocessableException(ErrorCode.INTERVAL_TOO_SHORT,
                    "The check interval must be at least " + settings.minIntervalHours() + " hours.");
        }
        return hours;
    }

    public List<String> sections(WatchMode mode, List<String> keys) {
        if (mode == WatchMode.WHOLE_PAGE) {
            return List.of();
        }
        if (keys == null || keys.isEmpty()) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Choose at least one section.");
        }
        return keys.stream().distinct().toList();
    }
}
