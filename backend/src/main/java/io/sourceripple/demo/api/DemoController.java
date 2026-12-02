package io.sourceripple.demo.api;

import io.sourceripple.demo.application.DemoFixtureService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/demo")
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoController {

    private static final MediaType HTML_UTF8 = MediaType.parseMediaType("text/html;charset=UTF-8");
    private static final MediaType RSS_UTF8 = MediaType.parseMediaType("application/rss+xml;charset=UTF-8");

    private final DemoFixtureService fixtures;

    public DemoController(DemoFixtureService fixtures) {
        this.fixtures = fixtures;
    }

    @GetMapping("/vendor/payments")
    public ResponseEntity<String> payments() {
        return ResponseEntity.ok().contentType(HTML_UTF8).body(fixtures.loadTemplate("payments.html"));
    }

    @GetMapping("/vendor/nutrition")
    public ResponseEntity<String> nutrition() {
        return ResponseEntity.ok().contentType(HTML_UTF8).body(fixtures.loadTemplate("nutrition.html"));
    }

    @GetMapping("/vendor/feed.xml")
    public ResponseEntity<String> feed() {
        return ResponseEntity.ok().contentType(RSS_UTF8).body(fixtures.loadTemplate("feed.xml"));
    }
}
