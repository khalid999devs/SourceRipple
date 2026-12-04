package io.sourceripple.dto.demo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(name = "Event")
public record DemoReceiverEvent(
        String eventId, Instant receivedAt, boolean signatureValid, SignatureResult verification) {}
