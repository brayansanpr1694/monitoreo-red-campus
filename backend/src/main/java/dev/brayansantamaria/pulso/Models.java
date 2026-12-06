package dev.brayansantamaria.pulso;

import java.time.Instant;
import java.util.List;

public final class Models {
    private Models() {}
    public record Sample(Instant at, boolean success, long latencyMs, String kind, String detail) {}
    public record Reading(String status, String kind, Long baselineMs, long thresholdMs, int baselineCount) {}
    public record ServiceView(String id, String name, String audience, String status, String message,
            Long latencyMs, Long baselineMs, long thresholdMs, int baselineCount, List<Sample> history) {}
    public record HistoryView(String serviceId, String serviceName, String mode, String scenario,
            Instant exportedAt, int availableSamples, List<Sample> samples) {}
    public record Step(String title, String action, String reason) {}
    public record IncidentView(String id, String title, String explanation, String hypothesis,
            String limitation, String kind, List<String> serviceIds, List<String> serviceNames,
            Instant firstObserved, Instant detectedAt, Instant resolvedAt, boolean acknowledged,
            List<String> evidence, List<Step> steps) {}
    public record Event(Instant at, String title, String detail, String type) {}
    public record Dashboard(String mode, String scenario, Instant lastUpdated, int intervalSeconds,
            List<ServiceView> services, List<IncidentView> incidents, List<Event> timeline) {}
}
