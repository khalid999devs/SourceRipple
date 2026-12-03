package io.sourceripple.demo.api;

import io.sourceripple.demo.application.receiver.DemoReceiverStore;
import io.sourceripple.demo.application.receiver.DemoReceiverStore.Event;
import io.sourceripple.demo.application.receiver.DemoSignatureVerifier;
import io.sourceripple.demo.application.receiver.DemoSignatureVerifier.Result;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.status.BadRequestException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
class DemoReceiverController {

    private static final int MAX_BODY_BYTES = 65536;
    private final DemoSignatureVerifier verifier;
    private final DemoReceiverStore events;

    DemoReceiverController(DemoSignatureVerifier verifier, DemoReceiverStore events) {
        this.verifier = verifier;
        this.events = events;
    }

    @PostMapping("/demo/receiver")
    ResponseEntity<Void> receive(HttpServletRequest request) throws IOException {
        String eventId = singleHeader(request, "X-SR-Event-Id");
        if (eventId == null || !eventId.matches("[A-Za-z0-9_.:-]{1,128}")) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Supply one valid event ID.");
        }
        byte[] body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "The demo event is too large.");
        }
        Result result = verifier.verify(
                singleHeader(request, "X-SR-Timestamp"), singleHeader(request, "X-SR-Signature"), body);
        events.record(eventId, result);
        if (result != Result.VALID) {
            throw new InsufficientAuthenticationException("Invalid demo webhook signature.");
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/admin/demo/receiver/events")
    List<Event> events() {
        return events.list();
    }

    private static String singleHeader(HttpServletRequest request, String name) {
        var values = request.getHeaders(name);
        if (!values.hasMoreElements()) {
            return null;
        }
        String value = values.nextElement();
        return values.hasMoreElements() ? null : value;
    }
}
