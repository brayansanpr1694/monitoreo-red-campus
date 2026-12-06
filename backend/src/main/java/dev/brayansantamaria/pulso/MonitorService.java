package dev.brayansantamaria.pulso;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import static dev.brayansantamaria.pulso.Models.*;

@Service
public class MonitorService {
    private final MonitorSettings settings;
    private final HttpProbe probe;
    private final Map<String, State> states = new LinkedHashMap<>();
    private final Map<String, Incident> open = new LinkedHashMap<>();
    private final List<Incident> archive = new ArrayList<>();
    private final Deque<Event> events = new ArrayDeque<>();
    private String scenario = "DNS";
    private Instant lastUpdated = Instant.now();
    private int sequence;
    private static final Set<String> SCENARIOS = Set.of("NORMAL", "DNS", "PORTAL", "LATENCY");

    public MonitorService(MonitorSettings settings) {
        settings.validate(); this.settings = settings; probe = new HttpProbe(settings.getTimeoutMs());
        if (demo()) seed("DNS");
        else settings.getTargets().forEach(target -> states.put(target.id(), new State(target)));
    }
    boolean demo() { return settings.getMode().equals("DEMO"); }
    @Scheduled(fixedDelayString="${monitor.interval-ms:5000}")
    public void tick() {
        if (demo()) {
            synchronized (this) {
                for (State state : states.values()) state.add(demoSample(state.target.id(), scenario, Instant.now()));
                correlate();
            }
        } else {
            // Parallel bounded-time HTTP checks; snapshots remain available during network I/O.
            Map<String, Sample> collected = new LinkedHashMap<>();
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                Map<String, Future<Sample>> futures = new LinkedHashMap<>();
                settings.getTargets().forEach(t -> futures.put(t.id(), executor.submit(() -> probe.check(t.url()))));
                for (var entry : futures.entrySet()) {
                    try { collected.put(entry.getKey(), entry.getValue().get()); }
                    catch (InterruptedException error) { Thread.currentThread().interrupt(); return; }
                    catch (Exception error) { collected.put(entry.getKey(), new Sample(Instant.now(),false,0,"CONNECTION","La sonda no completó la comprobación")); }
                }
            }
            synchronized (this) { collected.forEach((id,sample) -> states.get(id).add(sample)); correlate(); }
        }
    }
    public synchronized Dashboard scenario(String requested) {
        if (!demo()) throw new IllegalStateException("Los escenarios solo están disponibles en DEMO");
        if (requested==null || !SCENARIOS.contains(requested)) throw new IllegalArgumentException("Escenario no válido");
        seed(requested); return snapshot();
    }
    private void seed(String selected) {
        scenario = selected; states.clear(); open.clear(); archive.clear(); events.clear();
        List<MonitorSettings.Target> targets = List.of(
                new MonitorSettings.Target("campus", "Campus virtual", "Clases y actividades", ""),
                new MonitorSettings.Target("portal", "Portal académico", "Notas y matrícula", ""),
                new MonitorSettings.Target("biblioteca", "Biblioteca digital", "Consulta e investigación", ""),
                new MonitorSettings.Target("correo", "Correo institucional", "Comunicación del campus", ""));
        Instant now = Instant.now();
        for (var target : targets) {
            State state = new State(target); states.put(target.id(),state);
            for (int i=0;i<12;i++) state.add(demoSample(target.id(),"NORMAL",now.minusSeconds(75L-i*5L)));
        }
        event("Demostración preparada", "Historial y fallos sintéticos. No corresponden a una universidad real.", "INFO");
        for (int i=0;i<3;i++) {
            Instant at = now.minusSeconds(10L-i*5L);
            states.values().forEach(state -> state.add(demoSample(state.target.id(),selected,at)));
        }
        correlate();
    }
    private Sample demoSample(String id,String selected,Instant at) {
        long base = switch(id) { case "campus" -> 160; case "portal" -> 145; case "biblioteca" -> 110; default -> 190; };
        long latency = base + Math.floorMod(at.getEpochSecond()*7L+id.length(),25)-12;
        if (selected.equals("DNS") && !id.equals("correo")) return new Sample(at,false,2400,"DNS","Simulación: no se resolvió el nombre del servicio");
        if (selected.equals("PORTAL") && id.equals("portal")) return new Sample(at,false,320,"HTTP","Simulación: HTTP 503");
        if (selected.equals("LATENCY") && id.equals("campus")) return new Sample(at,true,1050+Math.floorMod(at.getEpochSecond(),70),"OK","Simulación: HTTP 200 con demora");
        return new Sample(at,true,latency,"OK","Simulación: HTTP 200");
    }
    private void correlate() {
        lastUpdated = Instant.now();
        List<State> affected = states.values().stream().filter(s -> Set.of("DOWN","SLOW").contains(s.reading.status())).toList();
        List<State> dns = affected.stream().filter(s -> s.reading.kind().equals("DNS")).toList();
        Map<String,List<State>> groups = new LinkedHashMap<>();
        for (State state : affected) {
            String key = dns.size()>=2 && state.reading.kind().equals("DNS") ? "shared-dns" : state.target.id()+":"+state.reading.kind();
            groups.computeIfAbsent(key,k -> new ArrayList<>()).add(state);
        }
        for (String key : new ArrayList<>(open.keySet())) {
            if (!groups.containsKey(key)) {
                Incident incident=open.remove(key); incident.resolvedAt=lastUpdated; archive.add(incident);
                event("Se recuperó un incidente", incident.title+". Confirmado por dos comprobaciones correctas o cambio de agrupación; revisa los servicios.","RECOVERY");
            }
        }
        for (var entry : groups.entrySet()) {
            Incident incident=open.get(entry.getKey());
            if (incident==null) {
                incident=new Incident("inc-"+(++sequence),entry.getValue());
                open.put(entry.getKey(),incident);
                event("Nueva incidencia detectada",incident.title,"INCIDENT");
            } else incident.refresh(entry.getValue());
        }
        if (archive.size()>50) archive.removeFirst();
    }
    public synchronized Dashboard snapshot() {
        List<IncidentView> incidents=new ArrayList<>();
        open.values().forEach(i->incidents.add(i.view()));
        for (int i=archive.size()-1;i>=0 && incidents.size()<30;i--) incidents.add(archive.get(i).view());
        return new Dashboard(settings.getMode(),demo()?scenario:"LIVE",lastUpdated,(int)(settings.getIntervalMs()/1000),
                states.values().stream().map(State::view).toList(),incidents,List.copyOf(events));
    }
    public synchronized IncidentView acknowledge(String id) {
        Incident incident=find(id);
        if (incident.resolvedAt!=null) throw new IllegalArgumentException("El incidente ya está cerrado");
        if (!incident.acknowledged) { incident.acknowledged=true; event("Incidente en atención",incident.title+". Esto no marca los servicios como recuperados.","ACTION"); }
        return incident.view();
    }
    public synchronized IncidentView incident(String id) { return find(id).view(); }
    public synchronized HistoryView history(String id, int limit) {
        if (limit < 1 || limit > 60) throw new IllegalArgumentException("limit debe estar entre 1 y 60");
        State state = states.get(id);
        if (state == null) throw new NoSuchElementException("Servicio no encontrado");
        List<Sample> samples = List.copyOf(state.history);
        return new HistoryView(state.target.id(), state.target.name(), settings.getMode(),
                demo() ? scenario : "LIVE", Instant.now(), samples.size(),
                List.copyOf(samples.subList(Math.max(0, samples.size() - limit), samples.size())));
    }
    private Incident find(String id) {
        return java.util.stream.Stream.concat(open.values().stream(),archive.stream()).filter(i->i.id.equals(id)).findFirst().orElseThrow(()->new NoSuchElementException("Incidente no encontrado"));
    }
    private void event(String title,String detail,String type) {
        events.addFirst(new Event(Instant.now(),title,detail,type));
        while(events.size()>30) events.removeLast();
    }
    private static final class State {
        final MonitorSettings.Target target;
        final AnomalyDetector detector=new AnomalyDetector();
        final Deque<Sample> history=new ArrayDeque<>();
        Reading reading=new Reading("UNKNOWN","UNKNOWN",null,0,0);
        State(MonitorSettings.Target target) { this.target=target; }
        void add(Sample sample) { history.addLast(sample); if(history.size()>60) history.removeFirst(); reading=detector.accept(sample); }
        ServiceView view() {
            Sample last=history.peekLast();
            String message=switch(reading.status()) {
                case "DOWN" -> "No se completaron tres comprobaciones consecutivas";
                case "SLOW" -> "Responde más lento que su comportamiento habitual";
                case "OBSERVING" -> "Hay una señal aislada; esperando confirmación";
                case "UNKNOWN" -> "Esperando la primera comprobación";
                default -> reading.baselineCount()<5 ? "Aprendiendo su tiempo habitual" : "Responde dentro de su tiempo habitual";
            };
            return new ServiceView(target.id(),target.name(),target.audience(),reading.status(),message,
                    last==null||!last.success()?null:last.latencyMs(),reading.baselineMs(),reading.thresholdMs(),reading.baselineCount(),List.copyOf(history));
        }
    }
    private static final class Incident {
        final String id,kind,title;
        final Instant firstObserved,detectedAt;
        Instant resolvedAt;
        boolean acknowledged;
        List<State> affected;
        List<String> evidence=List.of();
        Incident(String id,List<State> affected) {
            this.id=id; this.affected=List.copyOf(affected); kind=affected.getFirst().reading.kind();
            detectedAt=Instant.now();
            List<Sample> history=new ArrayList<>(affected.getFirst().history);
            firstObserved=history.get(Math.max(0,history.size()-3)).at();
            title=kind.equals("DNS") ? affected.size()>1 ? "Varios servicios no resuelven sus nombres" : "No se pudo encontrar la dirección del servicio"
                    : kind.equals("LATENCY") ? affected.getFirst().target.name()+" responde con demora"
                    : affected.getFirst().target.name()+" necesita atención";
            refresh(affected);
        }
        void refresh(List<State> current) {
            boolean awaitingRecovery = current.stream().anyMatch(state -> {
                Sample sample=state.history.peekLast();
                return sample.success() && (!state.reading.kind().equals("LATENCY") || sample.latencyMs() <= state.reading.thresholdMs());
            });
            if (awaitingRecovery && !evidence.isEmpty()) return;
            affected=List.copyOf(current);
            List<String> evidence=new ArrayList<>();
            for(State state:affected) {
                Sample sample=state.history.peekLast();
                evidence.add(state.target.name()+": "+sample.detail());
                if(kind.equals("LATENCY")) evidence.add("Tiempo observado: "+sample.latencyMs()+" ms. Mediana habitual: "+state.reading.baselineMs()+" ms. Umbral: "+state.reading.thresholdMs()+" ms.");
            }
            this.evidence=List.copyOf(evidence);
        }
        IncidentView view() {
            String explanation=kind.equals("DNS") ? "Las comprobaciones no obtuvieron una dirección para abrir estos servicios. Se agrupan para investigar un patrón compartido."
                    :kind.equals("LATENCY") ? "El servicio sigue respondiendo, pero su tiempo superó el umbral personal durante tres comprobaciones."
                    :"La sonda no completó tres comprobaciones correctas del servicio. El detalle permite distinguir una respuesta HTTP de un problema de conexión.";
            String hypothesis=kind.equals("DNS") ? "Revisar resolución de nombres desde el punto de observación."
                    :kind.equals("LATENCY") ? "Revisar la ruta y la carga del servicio antes de atribuir la demora a un equipo."
                    :"Revisar el destino y el resultado HTTP antes de reiniciar equipos.";
            List<Step> steps=kind.equals("DNS") ? List.of(
                    new Step("Comprueba el alcance","Abre el mismo servicio desde otro equipo o punto de red.","Permite distinguir una condición de la sonda de un fallo compartido."),
                    new Step("Contrasta la resolución","Consulta el nombre exacto con el resolvedor autorizado del campus.","Compara dirección, error y hora con la evidencia de la sonda."),
                    new Step("Verifica la recuperación","Espera dos comprobaciones correctas y confirma el acceso a la aplicación.","Resolver un nombre no comprueba un inicio de sesión ni una actividad completa."))
                    :List.of(new Step("Revisa la evidencia","Comprueba el código HTTP o la condición de tiempo registrada.","Una respuesta 503 y una espera agotada requieren comprobaciones distintas."),
                    new Step("Compara desde otro punto","Prueba la misma URL desde un equipo autorizado.","Un único punto de observación no representa todo el campus."),
                    new Step("Confirma el resultado","Espera dos comprobaciones correctas y prueba la función del servicio.","Marcar en atención no resuelve el fallo ni demuestra recuperación funcional."));
            return new IncidentView(id,title,explanation,hypothesis,"Es una hipótesis de investigación, no una causa raíz demostrada. Una sonda HTTP no mide usuarios afectados, señal Wi-Fi ni tráfico completo.",kind,
                    affected.stream().map(s->s.target.id()).toList(),affected.stream().map(s->s.target.name()).toList(),firstObserved,detectedAt,resolvedAt,acknowledged,List.copyOf(evidence),steps);
        }
    }
}
