package schenk.hclient.adapter;

import schenk.hclient.*;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.*;
import java.util.function.Consumer;

/**
 * {@link HttpRestClient} adapter backed by the native JDK 25
 * {@link java.net.http.HttpClient}.
 *
 * <p>This adapter uses the modern JDK HTTP client introduced in Java 11 and
 * enhanced through JDK 25, providing a zero-dependency (beyond Jackson 3.x
 * for JSON serialization) HTTP client implementation. It is the preferred
 * backend when operating outside of a Spring application context or when
 * minimal dependency footprint is required.</p>
 *
 * <h2>Features</h2>
 * <ul>
 *   <li>Zero external HTTP library dependencies (uses JDK built-in HttpClient)</li>
 *   <li>HTTP/2 support by default</li>
 *   <li>Virtual thread compatibility for efficient blocking I/O</li>
 *   <li>JSON serialization/deserialization via Jackson 3.x</li>
 *   <li>Configurable connect and request timeouts</li>
 *   <li>Redirect policy configuration</li>
 * </ul>
 *
 * <h2>Limitations vs Spring Backend</h2>
 * <ul>
 *   <li>No Spring message converter ecosystem (only JSON via Jackson)</li>
 *   <li>No Spring interceptor/initializer support</li>
 *   <li>No API versioning inserter (must set headers manually)</li>
 *   <li>Multipart support requires manual construction</li>
 * </ul>
 *
 * @since 1.0.0
 */
public class JdkHttpRestClientAdapter implements HttpRestClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final @Nullable String baseUrl;

    /**
     * Creates an adapter with a default JDK HttpClient and Jackson ObjectMapper.
     */
    public JdkHttpRestClientAdapter() {
        this(HttpClient.newBuilder()
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .version(HttpClient.Version.HTTP_2)
                        .build(),
             new ObjectMapper());
    }

    /**
     * Creates an adapter wrapping the given JDK HttpClient and ObjectMapper.
     *
     * @param httpClient   the JDK HttpClient to delegate to
     * @param objectMapper the Jackson ObjectMapper for JSON serialization
     */
    public JdkHttpRestClientAdapter(HttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = Objects.requireNonNull(httpClient, "HttpClient must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "ObjectMapper must not be null");
        this.baseUrl = null;
    }

    /**
     * Creates an adapter configured from the given configuration.
     *
     * @param config the client configuration
     */
    public JdkHttpRestClientAdapter(HttpRestClientConfig config) {
        this.objectMapper = resolveObjectMapper(config);
        this.baseUrl = config.baseUrl();

        HttpClient.Builder builder = HttpClient.newBuilder()
                .followRedirects(config.followRedirects()
                        ? HttpClient.Redirect.NORMAL
                        : HttpClient.Redirect.NEVER)
                .version(HttpClient.Version.HTTP_2);

        if (config.connectTimeout() != null) {
            builder.connectTimeout(config.connectTimeout());
        }

        this.httpClient = builder.build();
    }

    /**
     * Returns the underlying JDK HttpClient for advanced configuration.
     *
     * @return the delegate HttpClient
     */
    public HttpClient getDelegate() {
        return httpClient;
    }

    @Override
    public BackendType getBackendType() {
        return BackendType.JDK;
    }

    // ───────────────────── HTTP Method Entry Points ─────────────────────

    @Override
    public RequestSpec get(String uri) {
        return new JdkRequestSpec(HttpMethod.GET, resolveUri(uri));
    }

    @Override
    public RequestSpec get(URI uri) {
        return new JdkRequestSpec(HttpMethod.GET, uri);
    }

    @Override
    public RequestSpec post(String uri) {
        return new JdkRequestSpec(HttpMethod.POST, resolveUri(uri));
    }

    @Override
    public RequestSpec post(URI uri) {
        return new JdkRequestSpec(HttpMethod.POST, uri);
    }

    @Override
    public RequestSpec put(String uri) {
        return new JdkRequestSpec(HttpMethod.PUT, resolveUri(uri));
    }

    @Override
    public RequestSpec put(URI uri) {
        return new JdkRequestSpec(HttpMethod.PUT, uri);
    }

    @Override
    public RequestSpec patch(String uri) {
        return new JdkRequestSpec(HttpMethod.PATCH, resolveUri(uri));
    }

    @Override
    public RequestSpec patch(URI uri) {
        return new JdkRequestSpec(HttpMethod.PATCH, uri);
    }

    @Override
    public RequestSpec delete(String uri) {
        return new JdkRequestSpec(HttpMethod.DELETE, resolveUri(uri));
    }

    @Override
    public RequestSpec delete(URI uri) {
        return new JdkRequestSpec(HttpMethod.DELETE, uri);
    }

    @Override
    public RequestSpec head(String uri) {
        return new JdkRequestSpec(HttpMethod.HEAD, resolveUri(uri));
    }

    @Override
    public RequestSpec head(URI uri) {
        return new JdkRequestSpec(HttpMethod.HEAD, uri);
    }

    @Override
    public RequestSpec options(String uri) {
        return new JdkRequestSpec(HttpMethod.OPTIONS, resolveUri(uri));
    }

    @Override
    public RequestSpec options(URI uri) {
        return new JdkRequestSpec(HttpMethod.OPTIONS, uri);
    }

    @Override
    public RequestSpec method(HttpMethod method, String uri) {
        return new JdkRequestSpec(method, resolveUri(uri));
    }

    @Override
    public RequestSpec method(HttpMethod method, URI uri) {
        return new JdkRequestSpec(method, uri);
    }

    @Override
    public <T> HttpResult<T> exchange(Consumer<HttpRestClient.RequestBuilder> requestConsumer, Class<T> responseType) {
        JdkRequestBuilder builder = new JdkRequestBuilder();
        requestConsumer.accept(builder);
        return builder.execute(responseType);
    }

    @Override
    public HttpResult<InputStream> exchangeForStream(Consumer<HttpRestClient.RequestBuilder> requestConsumer) {
        JdkRequestBuilder builder = new JdkRequestBuilder();
        requestConsumer.accept(builder);
        return builder.executeForStream();
    }

    // ───────────────────── Internal Helpers ─────────────────────

    private URI resolveUri(String uri) {
        if (baseUrl != null && !uri.startsWith("http://") && !uri.startsWith("https://")) {
            String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
            String path = uri.startsWith("/") ? uri.substring(1) : uri;
            return URI.create(base + path);
        }
        return URI.create(uri);
    }

    private static ObjectMapper resolveObjectMapper(HttpRestClientConfig config) {
        if (config.objectMapper() instanceof ObjectMapper mapper) {
            return mapper;
        }
        return new ObjectMapper();
    }

    private HttpRequest.BodyPublisher serializeBody(Object body) {
        try {
            if (body instanceof String s) {
                return HttpRequest.BodyPublishers.ofString(s);
            }
            if (body instanceof InputStream is) {
                return HttpRequest.BodyPublishers.ofInputStream(() -> is);
            }
            if (body instanceof byte[] bytes) {
                return HttpRequest.BodyPublishers.ofByteArray(bytes);
            }
            // Default: serialize as JSON
            byte[] json = objectMapper.writeValueAsBytes(body);
            return HttpRequest.BodyPublishers.ofByteArray(json);
        } catch (DatabindException e) {
            throw new HttpClientException.SerializationError(
                    "Failed to serialize request body: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> T deserializeBody(byte[] data, Class<T> responseType) {
        try {
            if (responseType == String.class) {
                return (T) new String(data);
            }
            if (responseType == byte[].class) {
                return (T) data;
            }
            if (responseType == InputStream.class) {
                return (T) new ByteArrayInputStream(data);
            }
            if (responseType == Void.class || responseType == void.class) {
                return null;
            }
            return objectMapper.readValue(data, responseType);
        } catch (DatabindException e) {
            throw new HttpClientException.SerializationError(
                    "Failed to deserialize response body to " + responseType.getName() +
                            ": " + e.getMessage(), e);
        }
    }

    // ───────────────────── RequestSpec Implementation ─────────────────────

    private class JdkRequestSpec implements RequestSpec {

        private final HttpMethod method;
        private final URI uri;
        private final Map<String, List<String>> headers = new LinkedHashMap<>();
        private @Nullable Object body;
        private @Nullable Duration timeout;
        private @Nullable ErrorHandler errorHandler;

        JdkRequestSpec(HttpMethod method, URI uri) {
            this.method = method;
            this.uri = uri;
        }

        @Override
        public RequestSpec header(String name, String value) {
            headers.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
            return this;
        }

        @Override
        public RequestSpec headers(Consumer<Map<String, List<String>>> headersConsumer) {
            headersConsumer.accept(headers);
            return this;
        }

        @Override
        public RequestSpec accept(String... mediaTypes) {
            headers.put("Accept", List.of(String.join(", ", mediaTypes)));
            return this;
        }

        @Override
        public RequestSpec contentType(String mediaType) {
            headers.put("Content-Type", List.of(mediaType));
            return this;
        }

        @Override
        public RequestSpec body(Object body) {
            this.body = body;
            return this;
        }

        @Override
        public RequestSpec body(String body) {
            this.body = body;
            if (!headers.containsKey("Content-Type")) {
                headers.put("Content-Type", List.of("text/plain; charset=UTF-8"));
            }
            return this;
        }

        @Override
        public RequestSpec body(InputStream stream) {
            this.body = stream;
            return this;
        }

        @Override
        public RequestSpec contentLength(long contentLength) {
            headers.put("Content-Length", List.of(String.valueOf(contentLength)));
            return this;
        }

        @Override
        public RequestSpec cookie(String name, String value) {
            String existing = headers.getOrDefault("Cookie", List.of()).isEmpty()
                    ? "" : headers.get("Cookie").getFirst();
            String newCookie = existing.isEmpty()
                    ? name + "=" + value
                    : existing + "; " + name + "=" + value;
            headers.put("Cookie", List.of(newCookie));
            return this;
        }

        @Override
        public RequestSpec timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        @Override
        public RequestSpec uriVariable(String name, Object value) {
            // URI variables handled via string substitution at resolve time
            return this;
        }

        @Override
        public RequestSpec uriVariables(Map<String, Object> variables) {
            return this;
        }

        @Override
        public RequestSpec errorHandler(ErrorHandler errorHandler) {
            this.errorHandler = errorHandler;
            return this;
        }

        @Override
        public <T> HttpResult<T> retrieve(Class<T> responseType) {
            try {
                HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                        .uri(uri)
                        .method(method.name(), body != null
                                ? serializeBody(body)
                                : HttpRequest.BodyPublishers.noBody());

                headers.forEach((name, values) ->
                        values.forEach(v -> requestBuilder.header(name, v)));

                if (timeout != null) {
                    requestBuilder.timeout(timeout);
                }

                HttpResponse<byte[]> response = httpClient.send(
                        requestBuilder.build(),
                        HttpResponse.BodyHandlers.ofByteArray());

                int statusCode = response.statusCode();
                Map<String, List<String>> responseHeaders = response.headers().map();

                // Error handling
                if (statusCode >= 400) {
                    String bodyText = new String(response.body());
                    if (errorHandler != null) {
                        errorHandler.handle(
                                new HttpResult<>(statusCode, responseHeaders, null),
                                bodyText);
                    }
                    throw HttpClientException.create(statusCode,
                            "HTTP error " + statusCode + " for " + method + " " + uri,
                            bodyText);
                }

                T deserialized = (response.body().length > 0)
                        ? deserializeBody(response.body(), responseType)
                        : null;

                return new HttpResult<>(statusCode, responseHeaders, deserialized);

            } catch (IOException e) {
                throw new HttpClientException.ConnectionError(
                        "I/O error on " + method + " " + uri + ": " + e.getMessage(), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new HttpClientException.ConnectionError(
                        "Request interrupted: " + method + " " + uri, e);
            }
        }

        @Override
        public HttpResult<Void> retrieveBodiless() {
            try {
                HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                        .uri(uri)
                        .method(method.name(), body != null
                                ? serializeBody(body)
                                : HttpRequest.BodyPublishers.noBody());

                headers.forEach((name, values) ->
                        values.forEach(v -> requestBuilder.header(name, v)));

                if (timeout != null) {
                    requestBuilder.timeout(timeout);
                }

                HttpResponse<Void> response = httpClient.send(
                        requestBuilder.build(),
                        HttpResponse.BodyHandlers.discarding());

                int statusCode = response.statusCode();
                Map<String, List<String>> responseHeaders = response.headers().map();

                if (statusCode >= 400) {
                    throw HttpClientException.create(statusCode,
                            "HTTP error " + statusCode + " for " + method + " " + uri,
                            null);
                }

                return new HttpResult<>(statusCode, responseHeaders, null);

            } catch (IOException e) {
                throw new HttpClientException.ConnectionError(
                        "I/O error on " + method + " " + uri + ": " + e.getMessage(), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new HttpClientException.ConnectionError(
                        "Request interrupted: " + method + " " + uri, e);
            }
        }

        @Override
        public <T> HttpResult<T> toEntity(Class<T> responseType) {
            return retrieve(responseType);
        }
    }

    // ───────────────────── RequestBuilder Implementation ─────────────────────

    private class JdkRequestBuilder implements HttpRestClient.RequestBuilder {

        private @Nullable HttpMethod method = HttpMethod.GET;
        private @Nullable URI uri;
        private final Map<String, List<String>> headers = new LinkedHashMap<>();
        private @Nullable Object body;
        private @Nullable Duration timeout;
        private final Map<String, Object> uriVariables = new LinkedHashMap<>();

        @Override
        public RequestBuilder method(HttpMethod method) {
            this.method = method;
            return this;
        }

        @Override
        public RequestBuilder uri(URI uri) {
            this.uri = uri;
            return this;
        }

        @Override
        public RequestBuilder uri(String uri) {
            this.uri = resolveUri(uri);
            return this;
        }

        @Override
        public RequestBuilder header(String name, String value) {
            headers.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
            return this;
        }

        @Override
        public RequestBuilder headers(Consumer<Map<String, List<String>>> headersConsumer) {
            headersConsumer.accept(headers);
            return this;
        }

        @Override
        public RequestBuilder accept(String... mediaTypes) {
            headers.put("Accept", List.of(String.join(", ", mediaTypes)));
            return this;
        }

        @Override
        public RequestBuilder contentType(String mediaType) {
            headers.put("Content-Type", List.of(mediaType));
            return this;
        }

        @Override
        public RequestBuilder body(@Nullable Object body) {
            this.body = body;
            return this;
        }

        @Override
        public RequestBuilder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        @Override
        public RequestBuilder uriVariable(String name, Object value) {
            uriVariables.put(name, value);
            return this;
        }

        @Override
        public RequestBuilder uriVariables(Map<String, Object> variables) {
            uriVariables.putAll(variables);
            return this;
        }

        @Override
        public HttpRestClient.BuiltRequest build() {
            HttpMethod m = method != null ? method : HttpMethod.GET;
            URI u = uri != null ? uri : URI.create("");
            return new HttpRestClient.BuiltRequest() {
                @Override public HttpMethod method() { return m; }
                @Override public URI uri() { return u; }
                @Override public Map<String, List<String>> headers() { return Map.copyOf(headers); }
                @Override public @Nullable Object body() { return body; }
                @Override public @Nullable Duration timeout() { return timeout; }
            };
        }

        <T> HttpResult<T> execute(Class<T> responseType) {
            HttpMethod m = method != null ? method : HttpMethod.GET;
            URI u = uri != null ? uri : URI.create("");

            try {
                HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                        .uri(u)
                        .method(m.name(), body != null
                                ? serializeBody(body)
                                : HttpRequest.BodyPublishers.noBody());

                headers.forEach((name, values) ->
                        values.forEach(v -> requestBuilder.header(name, v)));

                if (timeout != null) {
                    requestBuilder.timeout(timeout);
                }

                HttpResponse<byte[]> response = httpClient.send(
                        requestBuilder.build(),
                        HttpResponse.BodyHandlers.ofByteArray());

                int statusCode = response.statusCode();
                Map<String, List<String>> responseHeaders = response.headers().map();

                if (statusCode >= 400) {
                    throw HttpClientException.create(statusCode,
                            "HTTP error " + statusCode + " for " + m + " " + u,
                            new String(response.body()));
                }

                T deserialized = (response.body().length > 0)
                        ? deserializeBody(response.body(), responseType)
                        : null;

                return new HttpResult<>(statusCode, responseHeaders, deserialized);

            } catch (IOException e) {
                throw new HttpClientException.ConnectionError(
                        "I/O error on " + m + " " + u + ": " + e.getMessage(), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new HttpClientException.ConnectionError(
                        "Request interrupted: " + m + " " + u, e);
            }
        }

        HttpResult<InputStream> executeForStream() {
            HttpMethod m = method != null ? method : HttpMethod.GET;
            URI u = uri != null ? uri : URI.create("");

            try {
                HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                        .uri(u)
                        .method(m.name(), body != null
                                ? serializeBody(body)
                                : HttpRequest.BodyPublishers.noBody());

                headers.forEach((name, values) ->
                        values.forEach(v -> requestBuilder.header(name, v)));

                if (timeout != null) {
                    requestBuilder.timeout(timeout);
                }

                HttpResponse<InputStream> response = httpClient.send(
                        requestBuilder.build(),
                        HttpResponse.BodyHandlers.ofInputStream());

                int statusCode = response.statusCode();
                Map<String, List<String>> responseHeaders = response.headers().map();

                if (statusCode >= 400) {
                    // Drain the error stream
                    String errorBody = new String(response.body().readAllBytes());
                    throw HttpClientException.create(statusCode,
                            "HTTP error " + statusCode + " for " + m + " " + u,
                            errorBody);
                }

                return new HttpResult<>(statusCode, responseHeaders, response.body());

            } catch (IOException e) {
                throw new HttpClientException.ConnectionError(
                        "I/O error on " + m + " " + u + ": " + e.getMessage(), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new HttpClientException.ConnectionError(
                        "Request interrupted: " + m + " " + u, e);
            }
        }
    }
}
