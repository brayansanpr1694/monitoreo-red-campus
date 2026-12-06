package dev.brayansantamaria.pulso;

import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.time.Duration;
import java.time.Instant;
import static dev.brayansantamaria.pulso.Models.*;

public class HttpProbe {
    private final HttpClient client;
    private final Duration timeout;
    public HttpProbe(long timeoutMs) {
        timeout = Duration.ofMillis(timeoutMs);
        client = HttpClient.newBuilder().connectTimeout(timeout).followRedirects(HttpClient.Redirect.NEVER).build();
    }
    public Sample check(String url) {
        long start = System.nanoTime();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(timeout)
                    .method("HEAD", HttpRequest.BodyPublishers.noBody()).build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            int code = response.statusCode();
            boolean ok = code >= 200 && code < 400;
            return new Sample(Instant.now(), ok, elapsed(start), ok ? "OK" : "HTTP", "HTTP " + code);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return new Sample(Instant.now(), false, elapsed(start), "CONNECTION", "Sonda interrumpida");
        } catch (Exception error) {
            String kind = "CONNECTION";
            for (Throwable cause = error; cause != null; cause = cause.getCause()) {
                if (cause instanceof UnknownHostException || cause instanceof UnresolvedAddressException) { kind = "DNS"; break; }
                if (cause instanceof HttpTimeoutException) kind = "TIMEOUT";
            }
            String detail = switch (kind) {
                case "DNS" -> "El nombre configurado no se pudo resolver desde esta sonda";
                case "TIMEOUT" -> "No terminó la comprobación dentro del tiempo configurado";
                default -> "No se completó la conexión HTTP; revisar red, TLS y destino";
            };
            return new Sample(Instant.now(), false, elapsed(start), kind, detail);
        }
    }
    private long elapsed(long start) { return Math.max(1, (System.nanoTime()-start)/1_000_000); }
}
