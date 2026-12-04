package io.sourceripple.dto.monitor;

public record TickResponse(int sourcesProcessed, int deliveriesAttempted, long remainingDue) {}
