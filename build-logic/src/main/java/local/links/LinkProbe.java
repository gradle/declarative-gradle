package local.links;

import org.gradle.api.GradleException;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;

final class LinkProbe implements AutoCloseable {

    record Result(boolean works, String detail) {
    }

    private static final String USER_AGENT = "declarative-gradle-site-link-check";
    private static final int THREADS = 8;
    private static final int PER_HOST = 4;
    private static final int ATTEMPTS = 3;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);
    private static final Duration MAX_RETRY_AFTER = Duration.ofSeconds(30);
    private static final Set<Integer> RETRIED = Set.of(429, 500, 502, 503, 504);
    private static final Set<Integer> TRY_GET = Set.of(403, 405);

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(CONNECT_TIMEOUT)
            .build();
    private final Map<String, Semaphore> hosts = new ConcurrentHashMap<>();

    Map<String, Result> probeAll(Collection<String> urls) {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            Map<String, Future<Result>> futures = new LinkedHashMap<>();
            for (String url : urls) {
                futures.put(url, pool.submit(() -> probe(url)));
            }
            Map<String, Result> results = new LinkedHashMap<>();
            for (Map.Entry<String, Future<Result>> entry : futures.entrySet()) {
                try {
                    results.put(entry.getKey(), entry.getValue().get());
                } catch (ExecutionException e) {
                    results.put(entry.getKey(), new Result(false, String.valueOf(e.getCause())));
                }
            }
            return results;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GradleException("The check of the external links was cancelled.", e);
        } finally {
            pool.shutdownNow();
        }
    }

    @Override
    public void close() {
        client.close();
    }

    private Result probe(String url) throws InterruptedException {
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            return new Result(false, "not a valid URI: " + e.getMessage());
        }
        if (uri.getHost() == null) {
            return new Result(false, "no host");
        }
        Semaphore permits = hosts.computeIfAbsent(uri.getHost(), host -> new Semaphore(PER_HOST));
        permits.acquire();
        try {
            return attempt(uri);
        } finally {
            permits.release();
        }
    }

    private Result attempt(URI uri) throws InterruptedException {
        String failure = "no answer";
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            Duration wait = Duration.ofSeconds(attempt).plusMillis(ThreadLocalRandom.current().nextLong(250));
            try {
                HttpResponse<Void> response = send(uri, "HEAD");
                if (TRY_GET.contains(response.statusCode())) {
                    response = send(uri, "GET");
                }
                int status = response.statusCode();
                if (status >= 200 && status < 300) {
                    return new Result(true, "HTTP " + status);
                }
                failure = "HTTP " + status;
                if (!RETRIED.contains(status)) {
                    return new Result(false, failure);
                }
                wait = retryAfter(response).orElse(wait);
            } catch (IOException | RuntimeException e) {
                failure = e.getMessage() == null ? e.getClass().getSimpleName()
                        : e.getClass().getSimpleName() + ": " + e.getMessage();
            }
            if (attempt < ATTEMPTS) {
                Thread.sleep(wait.toMillis());
            }
        }
        return new Result(false, failure + ", after " + ATTEMPTS + " attempts");
    }

    private HttpResponse<Void> send(URI uri, String method) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .method(method, HttpRequest.BodyPublishers.noBody())
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .build();
        return client.send(request, HttpResponse.BodyHandlers.discarding());
    }

    private static Optional<Duration> retryAfter(HttpResponse<?> response) {
        return response.headers().firstValue("Retry-After")
                .map(String::trim)
                .map(LinkProbe::parseRetryAfter)
                .map(wait -> wait.isNegative() ? Duration.ZERO : wait)
                .map(wait -> wait.compareTo(MAX_RETRY_AFTER) > 0 ? MAX_RETRY_AFTER : wait);
    }

    private static Duration parseRetryAfter(String value) {
        try {
            return Duration.ofSeconds(Long.parseLong(value));
        } catch (NumberFormatException e) {
            try {
                Instant at = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
                return Duration.between(Instant.now(), at);
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }
    }
}
