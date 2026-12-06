package dev.brayansantamaria.pulso;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import static dev.brayansantamaria.pulso.Models.*;

/** Stateful hysteresis: 3 bad observations to open, 2 good ones to recover. */
public class AnomalyDetector {
    private final Deque<Long> baseline = new ArrayDeque<>();
    private int bad, good;
    private String candidate = "OK", active = "OK";
    public Reading accept(Sample sample) {
        long median = median(new ArrayList<>(baseline));
        List<Long> deviations = baseline.stream().map(n -> Math.abs(n - median)).toList();
        long threshold = Math.max(median + 150, Math.max((long)(median * 2.5), median + 6 * median(deviations)));
        String observed = !sample.success() ? sample.kind()
                : baseline.size() >= 5 && sample.latencyMs() > threshold ? "LATENCY" : "OK";
        if (observed.equals("OK")) {
            good++; bad = 0; candidate = "OK";
            if (good >= 2) active = "OK";
            if (active.equals("OK")) {
                baseline.addLast(sample.latencyMs());
                if (baseline.size() > 20) baseline.removeFirst();
            }
        } else {
            good = 0;
            bad = candidate.equals(observed) ? bad + 1 : 1;
            candidate = observed;
            if (bad >= 3) active = observed;
        }
        String status = !active.equals("OK") ? active.equals("LATENCY") ? "SLOW" : "DOWN"
                : !observed.equals("OK") ? "OBSERVING" : "HEALTHY";
        return new Reading(status, active.equals("OK") ? observed : active, baseline.isEmpty() ? null : median(new ArrayList<>(baseline)), threshold, baseline.size());
    }
    static long median(List<Long> values) {
        if (values.isEmpty()) return 0;
        List<Long> sorted = values.stream().sorted().toList();
        int middle = sorted.size()/2;
        return sorted.size()%2 == 1 ? sorted.get(middle) : (sorted.get(middle-1)+sorted.get(middle))/2;
    }
}
