package io.sourceripple.controller;

import io.sourceripple.dto.demo.DemoFixtureResponse;
import io.sourceripple.dto.demo.DemoReceiverEvent;
import io.sourceripple.dto.demo.SignatureResult;
import io.sourceripple.dto.demo.UpdateDemoFixtureRequest;
import io.sourceripple.exception.BadRequestException;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.service.demo.DemoFixtureService;
import io.sourceripple.service.demo.DemoReceiverService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Only active when sourceripple.demo.enabled is true. Serves the fake vendor pages and the fake webhook receiver.
@RestController
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoController {

    private static final MediaType HTML_UTF8 = MediaType.parseMediaType("text/html;charset=UTF-8");
    private static final MediaType RSS_UTF8 = MediaType.parseMediaType("application/rss+xml;charset=UTF-8");
    private static final int MAX_BODY_BYTES = 65536;

    private final DemoFixtureService fixtures;
    private final DemoReceiverService receiver;

    public DemoController(DemoFixtureService fixtures, DemoReceiverService receiver) {
        this.fixtures = fixtures;
        this.receiver = receiver;
    }

    @GetMapping("/demo/vendor/payments")
    public ResponseEntity<String> payments() {
        return ResponseEntity.ok().contentType(HTML_UTF8).body(fixtures.loadTemplate("payments.html"));
    }

    @GetMapping("/demo/vendor/nutrition")
    public ResponseEntity<String> nutrition() {
        return ResponseEntity.ok().contentType(HTML_UTF8).body(fixtures.loadTemplate("nutrition.html"));
    }

    @GetMapping("/demo/vendor/feed.xml")
    public ResponseEntity<String> feed() {
        return ResponseEntity.ok().contentType(RSS_UTF8).body(fixtures.loadTemplate("feed.xml"));
    }

    @GetMapping("/api/v1/admin/demo/fixture")
    public DemoFixtureResponse demoFixture() {
        return new DemoFixtureResponse(fixtures.currentVersion());
    }

    @PutMapping("/api/v1/admin/demo/fixture")
    public DemoFixtureResponse updateDemoFixture(@Valid @RequestBody UpdateDemoFixtureRequest request) {
        return new DemoFixtureResponse(fixtures.setVersion(request.version()));
    }

    @PostMapping("/demo/receiver")
    public ResponseEntity<Void> receive(HttpServletRequest request) throws IOException {
        String eventId = singleHeader(request, "X-SR-Event-Id");
        if (eventId == null || !eventId.matches("[A-Za-z0-9_.:-]{1,128}")) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Supply one valid event ID.");
        }

        byte[] body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "The demo event is too large.");
        }

        String timestamp = singleHeader(request, "X-SR-Timestamp");
        String signature = singleHeader(request, "X-SR-Signature");
        SignatureResult result = receiver.verify(timestamp, signature, body);
        receiver.record(eventId, result);

        if (result != SignatureResult.VALID) {
            throw new InsufficientAuthenticationException("Invalid demo webhook signature.");
        }

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/admin/demo/receiver/events")
    public List<DemoReceiverEvent> receiverEvents() {
        return receiver.list();
    }

    // Returns null when the header is missing or sent more than once.
    private static String singleHeader(HttpServletRequest request, String name) {
        var values = request.getHeaders(name);
        if (!values.hasMoreElements()) {
            return null;
        }

        String value = values.nextElement();
        return values.hasMoreElements() ? null : value;
    }
}
