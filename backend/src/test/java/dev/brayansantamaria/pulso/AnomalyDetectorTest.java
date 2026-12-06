package dev.brayansantamaria.pulso;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static dev.brayansantamaria.pulso.Models.*;

class AnomalyDetectorTest {
    Sample ok(long latency) { return new Sample(Instant.now(),true,latency,"OK","HTTP 200"); }
    Sample fail(String kind) { return new Sample(Instant.now(),false,2500,kind,"Error"); }
    AnomalyDetector learned() { var detector=new AnomalyDetector(); for(int i=0;i<12;i++) detector.accept(ok(100+i%3)); return detector; }
    @Test void isolatedFailureDoesNotOpenIncident() {
        var detector=learned(); assertEquals("OBSERVING",detector.accept(fail("DNS")).status());
        assertEquals("HEALTHY",detector.accept(ok(105)).status());
    }
    @Test void threeConsecutiveFailuresConfirmAndTwoSuccessesRecover() {
        var detector=learned(); detector.accept(fail("DNS")); detector.accept(fail("DNS"));
        assertEquals("DOWN",detector.accept(fail("DNS")).status());
        assertEquals("DOWN",detector.accept(ok(101)).status());
        assertEquals("HEALTHY",detector.accept(ok(102)).status());
    }
    @Test void changingFailureKindRestartsConfirmation() {
        var detector=learned(); detector.accept(fail("DNS")); detector.accept(fail("DNS"));
        assertEquals("OBSERVING",detector.accept(fail("HTTP")).status());
    }
    @Test void persistentLatencyIsDetectedWithoutPoisoningTheBaseline() {
        var detector=learned(); detector.accept(ok(1000)); detector.accept(ok(1000));
        Reading result=detector.accept(ok(1000)); assertEquals("SLOW",result.status());
        assertTrue(result.baselineMs()<120); assertEquals(12,result.baselineCount());
        assertEquals("SLOW",detector.accept(ok(110)).status());
        assertEquals("HEALTHY",detector.accept(ok(110)).status());
    }
    @Test void warmupDoesNotPretendToKnowTheNormalLatency() {
        var detector=new AnomalyDetector();
        assertEquals("HEALTHY",detector.accept(ok(1500)).status());
        assertEquals(2,detector.accept(ok(1600)).baselineCount());
    }
    @Test void medianHandlesBothSampleCounts() {
        assertEquals(20,AnomalyDetector.median(List.of(10L,100L,20L)));
        assertEquals(25,AnomalyDetector.median(List.of(10L,40L,20L,30L)));
    }
}
