package dev.brayansantamaria.pulso;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MonitorServiceTest {
    @Test void demoGroupsThreeDnsFailuresWithoutAffectingMail() {
        var monitor=new MonitorService(new MonitorSettings()); var d=monitor.snapshot();
        assertEquals("DEMO",d.mode()); assertEquals(1,d.incidents().size());
        assertEquals(3,d.incidents().getFirst().serviceIds().size());
        assertEquals("HEALTHY",d.services().stream().filter(s->s.id().equals("correo")).findFirst().orElseThrow().status());
    }
    @Test void acknowledgementDoesNotFixServiceHealth() {
        var monitor=new MonitorService(new MonitorSettings()); var incident=monitor.snapshot().incidents().getFirst();
        assertTrue(monitor.acknowledge(incident.id()).acknowledged());
        assertEquals(3,monitor.snapshot().services().stream().filter(s->s.status().equals("DOWN")).count());
        assertNull(monitor.snapshot().incidents().getFirst().resolvedAt());
    }
    @Test void everyDemoScenarioProducesTheExpectedState() {
        var monitor=new MonitorService(new MonitorSettings());
        assertTrue(monitor.scenario("NORMAL").incidents().isEmpty());
        assertEquals("LATENCY",monitor.scenario("LATENCY").incidents().getFirst().kind());
        assertEquals(List.of("portal"),monitor.scenario("PORTAL").incidents().getFirst().serviceIds());
        assertThrows(IllegalArgumentException.class,()->monitor.scenario("INVALID"));
    }
    @Test void liveProbeConfirmsRecoversAndPreservesEvidence() throws Exception {
        AtomicInteger status=new AtomicInteger(503);
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/health",exchange->{exchange.sendResponseHeaders(status.get(),-1);exchange.close();});
        server.start();
        try {
            var settings=new MonitorSettings();settings.setMode("LIVE");
            settings.setTargets(List.of(new MonitorSettings.Target("test","Servicio de prueba","Laboratorio","http://127.0.0.1:"+server.getAddress().getPort()+"/health")));
            var monitor=new MonitorService(settings);
            assertEquals("UNKNOWN",monitor.snapshot().services().getFirst().status());
            monitor.tick();monitor.tick();assertTrue(monitor.snapshot().incidents().isEmpty());
            monitor.tick();var original=monitor.snapshot().incidents().getFirst();assertEquals("HTTP",original.kind());
            status.set(200);monitor.tick();assertNull(monitor.snapshot().incidents().getFirst().resolvedAt());
            monitor.tick();var resolved=monitor.snapshot().incidents().getFirst();assertNotNull(resolved.resolvedAt());
            assertTrue(resolved.evidence().getFirst().contains("503"));
            assertEquals("HEALTHY",monitor.snapshot().services().getFirst().status());
            assertThrows(IllegalStateException.class,()->monitor.scenario("NORMAL"));
        } finally { server.stop(0); }
    }
    @Test void reportMarksDemoEvidenceAsSynthetic() {
        var monitor=new MonitorService(new MonitorSettings());var controller=new MonitorController(monitor);
        assertTrue(controller.report(monitor.snapshot().incidents().getFirst().id()).getBody().contains("DATOS SIMULADOS"));
    }
    @Test void settingsRejectDuplicateIdsAndNonHttpTargets() {
        var settings=new MonitorSettings();var target=new MonitorSettings.Target("a","A","Lab","https://example.com");
        settings.setTargets(List.of(target,target));assertThrows(IllegalArgumentException.class,settings::validate);
        settings.setTargets(List.of(new MonitorSettings.Target("a","A","Lab","file:///etc/passwd")));
        assertThrows(IllegalArgumentException.class,settings::validate);
    }
}
