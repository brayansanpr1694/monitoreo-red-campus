package dev.brayansantamaria.pulso;

import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import static dev.brayansantamaria.pulso.Models.*;
import static org.junit.jupiter.api.Assertions.*;

class HistoryTest {
    @Test void latestSamplesAreChronologicalAndMarkedAsDemo() {
        var monitor = new MonitorService(new MonitorSettings());
        var h = monitor.history("campus", 3);
        assertEquals("DEMO", h.mode()); assertEquals("DNS", h.scenario());
        assertEquals(15, h.availableSamples()); assertEquals(3, h.samples().size());
        assertTrue(h.samples().stream().allMatch(s -> s.kind().equals("DNS")));
        assertTrue(h.samples().getFirst().at().isBefore(h.samples().getLast().at()));
        assertThrows(UnsupportedOperationException.class, () -> h.samples().clear());
        monitor.scenario("NORMAL");
        assertEquals("DNS", h.scenario()); // La descarga no cambia cuando se reinicia la demo.
    }
    @Test void historyIsBoundedAndInvalidRequestsAreRejected() {
        var monitor = new MonitorService(new MonitorSettings());
        for (int i = 0; i < 80; i++) monitor.tick();
        assertEquals(60, monitor.history("campus", 60).availableSamples());
        assertEquals(1, monitor.history("campus", 1).samples().size());
        assertThrows(IllegalArgumentException.class, () -> monitor.history("campus", 0));
        assertThrows(IllegalArgumentException.class, () -> monitor.history("campus", 61));
        assertThrows(NoSuchElementException.class, () -> monitor.history("missing", 30));
    }
    @Test void liveHistoryDoesNotInventReadings() {
        var settings = new MonitorSettings(); settings.setMode("LIVE");
        settings.setTargets(List.of(new MonitorSettings.Target("local", "Local", "Lab", "http://127.0.0.1:1")));
        var h = new MonitorService(settings).history("local", 60);
        assertEquals("LIVE", h.mode()); assertEquals("LIVE", h.scenario());
        assertEquals(0, h.availableSamples()); assertTrue(h.samples().isEmpty());
    }
    @Test void csvEscapesTextAndProtectsSpreadsheetFormulas() {
        assertEquals("\"'  =1+1\"", HistoryCsv.cell("  =1+1"));
        assertEquals("\"a;\"\"b\"\"\ntexto\"", HistoryCsv.cell("a;\"b\"\ntexto"));
        Instant now = Instant.parse("2026-12-06T12:00:00Z");
        var h = new HistoryView("local", "=SUM(1)", "LIVE", "LIVE", now, 1,
                List.of(new Sample(now, false, 25, "HTTP", "HTTP 503")));
        String csv = HistoryCsv.render(h);
        assertTrue(csv.contains("\"'=SUM(1)\"")); assertTrue(csv.contains("\"LIVE\";\"LIVE\""));
        assertTrue(csv.contains("\"false\";\"25\";\"HTTP\";\"HTTP 503\""));
    }
    @Test void downloadHasCsvHeadersAndSyntheticOrigin() {
        var controller = new MonitorController(new MonitorService(new MonitorSettings()));
        var response = controller.historyCsv("campus", 2);
        assertEquals("text/csv; charset=UTF-8", response.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE));
        assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("attachment"));
        assertEquals(3, response.getBody().lines().count());
        assertTrue(response.getBody().contains("\"DEMO\";\"DNS\""));
        assertEquals(2, controller.history("campus", 2).samples().size());
    }
}
