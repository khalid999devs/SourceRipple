package io.sourceripple.notify.api.dto;

import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateWebhookRequest(@Size(max = 2048) String url, List<String> eventTypes, Boolean enabled) {}
