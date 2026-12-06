package dev.brayansantamaria.pulso;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "monitor")
public class MonitorSettings {
    private String mode = "DEMO";
    private long timeoutMs = 2500;
    private long intervalMs = 5000;
    private List<Target> targets = new ArrayList<>();
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public long getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(long timeoutMs) { this.timeoutMs = timeoutMs; }
    public long getIntervalMs() { return intervalMs; }
    public void setIntervalMs(long intervalMs) { this.intervalMs = intervalMs; }
    public List<Target> getTargets() { return targets; }
    public void setTargets(List<Target> targets) { this.targets = targets; }
    public record Target(String id, String name, String audience, String url) {}
    public void validate() {
        if (!Set.of("DEMO", "LIVE").contains(mode)) throw new IllegalArgumentException("monitor.mode debe ser DEMO o LIVE");
        if (timeoutMs < 100 || timeoutMs > 10000) throw new IllegalArgumentException("timeout-ms debe estar entre 100 y 10000");
        if (intervalMs < 1000 || intervalMs > 60000) throw new IllegalArgumentException("interval-ms debe estar entre 1000 y 60000");
        if (targets.size() > 20) throw new IllegalArgumentException("Máximo 20 servicios en este prototipo");
        Set<String> ids = new HashSet<>();
        for (Target target : targets) {
            if (target.id() == null || !target.id().matches("[a-z0-9-]{1,40}") || !ids.add(target.id())) throw new IllegalArgumentException("Identificador inválido o repetido");
            if (target.name() == null || target.name().isBlank()) throw new IllegalArgumentException("Nombre de servicio obligatorio");
            URI uri = URI.create(target.url());
            if (!Set.of("http", "https").contains(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null || uri.getFragment() != null) throw new IllegalArgumentException("URL HTTP/HTTPS válida sin credenciales ni fragmento requerida");
        }
    }
}
