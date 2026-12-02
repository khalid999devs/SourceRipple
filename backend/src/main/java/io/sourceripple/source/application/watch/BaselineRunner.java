package io.sourceripple.source.application.watch;

import java.util.UUID;

public interface BaselineRunner {

    Status runBaseline(UUID sourceId);

    enum Status {
        READY,
        FAILED,
        ALREADY_AVAILABLE
    }
}
