package dev.brayansantamaria.pulso;

import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import static dev.brayansantamaria.pulso.Models.*;

@RestController
@RequestMapping("/api")
public class MonitorController {
    private final MonitorService monitor;
    public MonitorController(MonitorService monitor) { this.monitor=monitor; }
    @GetMapping("/dashboard") public Dashboard dashboard() { return monitor.snapshot(); }
    @GetMapping("/services/{id}/history")
    public HistoryView history(@PathVariable String id, @RequestParam(defaultValue="30") int limit) {
        return monitor.history(id, limit);
    }
    @GetMapping("/services/{id}/history.csv")
    public ResponseEntity<String> historyCsv(@PathVariable String id, @RequestParam(defaultValue="60") int limit) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"pulso-historial.csv\"")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(HistoryCsv.render(monitor.history(id, limit)));
    }
    @PostMapping("/demo/scenario") public Dashboard scenario(@RequestBody Map<String,String> body) { return monitor.scenario(body.getOrDefault("scenario","")); }
    @PostMapping("/incidents/{id}/acknowledge") public IncidentView acknowledge(@PathVariable String id) { return monitor.acknowledge(id); }
    @GetMapping("/incidents/{id}/report") public ResponseEntity<String> report(@PathVariable String id) {
        IncidentView i=monitor.incident(id);
        String text="PULSO CAMPUS - INFORME DE INCIDENCIA\nOrigen: "+(monitor.demo()?"DEMOSTRACIÓN CON DATOS SIMULADOS":"Sondas HTTP configuradas")
                +"\nIncidente: "+i.id()+"\n"+i.title()+"\nServicios: "+String.join(", ",i.serviceNames())
                +"\nPrimera señal: "+i.firstObserved()+"\nDetección: "+i.detectedAt()+"\nEn atención: "+i.acknowledged()
                +"\nRecuperación: "+(i.resolvedAt()==null?"Pendiente":i.resolvedAt())+"\n\n"+i.explanation()+"\n\nEVIDENCIA\n"
                +String.join("\n",i.evidence())+"\n\nHIPÓTESIS\n"+i.hypothesis()+"\n"+i.limitation()+"\n";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"pulso-"+i.id()+".txt\"")
                .header(HttpHeaders.CONTENT_TYPE,"text/plain; charset=UTF-8").body(text);
    }
    @ExceptionHandler({IllegalArgumentException.class,IllegalStateException.class})
    public ResponseEntity<Map<String,String>> invalid(RuntimeException error) { return ResponseEntity.badRequest().body(Map.of("message",error.getMessage())); }
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String,String>> missing(NoSuchElementException error) { return ResponseEntity.status(404).body(Map.of("message",error.getMessage())); }
}
