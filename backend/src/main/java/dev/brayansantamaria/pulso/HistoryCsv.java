package dev.brayansantamaria.pulso;

import java.util.stream.Collectors;
import java.util.stream.Stream;
import static dev.brayansantamaria.pulso.Models.*;

/** Exporta una instantánea acotada y conserva el origen DEMO/LIVE en cada fila. */
final class HistoryCsv {
    private HistoryCsv() {}
    static String render(HistoryView history) {
        StringBuilder csv = new StringBuilder("\ufeffobservado_en;modo;escenario;servicio_id;servicio;correcta;latencia_ms;tipo;detalle;exportado_en\r\n");
        for (Sample sample : history.samples()) {
            csv.append(Stream.of(sample.at().toString(), history.mode(), history.scenario(),
                    history.serviceId(), history.serviceName(), Boolean.toString(sample.success()),
                    Long.toString(sample.latencyMs()), sample.kind(), sample.detail(), history.exportedAt().toString())
                    .map(HistoryCsv::cell).collect(Collectors.joining(";"))).append("\r\n");
        }
        return csv.toString();
    }
    static String cell(String value) {
        String text = value == null ? "" : value;
        String stripped = text.stripLeading();
        if (!stripped.isEmpty() && "=+-@\t\r\n".indexOf(stripped.charAt(0)) >= 0
                || text.startsWith("\t") || text.startsWith("\r") || text.startsWith("\n")) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
