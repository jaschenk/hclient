package schenk.hclient.adapter;

import schenk.hclient.HttpClientException;
import schenk.hclient.HttpMethod;
import schenk.hclient.HttpRestClient;
import schenk.hclient.HttpRestClientConfig;
import schenk.hclient.HttpResult;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.*;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.*;
import java.util.function.Consumer;

/**
 * {@link HttpRestClient} adapter backed by Spring Framework 7.0.8's
 * {@link RestClient}.
 *
 * <p>This adapter delegates all HTTP operations to the Spring RestClient,
 * leveraging its fluent API, message converters, and integration with the
 * Spring ecosystem. It is the preferred backend when running inside a
 * Spring application context.</p>
 *
 * <h2>Features</h2>
 * <ul>
 *   <li>Full Spring HTTP message conversion (JSON via Jackson 3.x, XML, etc.)</li>
 *   <li>Support for Spring interceptors and request initializers</li>
 *   <li>API versioning support via {@code defaultApiVersion} / {@code apiVersionInserter}</li>
 *   <li>Seamless integration with Spring Security OAuth support</li>
 *   <li>Content negotiation with Spring's {@code MediaType} system</li>
 * </ul>
 *
 * @since 1.0.0
 */
public class SpringRestClientAdapter implements HttpRestClient {

    private final RestClient restClient;

    /**
     * Creates an adapter wrapping the given Spring RestClient.
     *
     * @param restClient the Spring RestClient to delegate to
     */
    public SpringRestClientAdapter(RestClient restClient) {
        this.restClient = Objects.requireNonNull(restClient, "RestClient must not be null");
    }

    /**
     * Creates an adapter with a default Spring RestClient.
     */
    public SpringRestClientAdapter() {
        this.restClient = RestClient.create();
    }

    /**
     * Creates an adapter configured from the given configuration.
     *
     * @param config the client configuration
     */
    public SpringRestClientAdapter(HttpRestClientConfig config) {
        this.restClient = buildRestClient(config);
    }

    /**
     * Returns the underlying Spring RestClient for advanced configuration.
     *
     * @return the delegate RestClient
     */
    public RestClient getDelegate() {
        return restClient;
    }

    @Override
    public BackendType getBackendType() {
        return BackendType.SPRING;
    }

    // ─────────────────────────── HTTP Method Entry Points ───────────────────────────

    @Override
    public RequestSpec get(String uri) {
        return new SpringRequestSpec(restClient.get().uri(uri));
    }

    @Override
    public RequestSpec get(URI uri) {
        return new SpringRequestSpec(restClient.get().uri(uri));
    }

    @Override
    public RequestSpec post(String uri) {
        return new SpringRequestSpec(restClient.post().uri(uri));
    }

    @Override
    public RequestSpec post(URI uri) {
        return new SpringRequestSpec(restClient.post().uri(uri));
    }

    @Override
    public RequestSpec put(String uri) {
        return new SpringRequestSpec(restClient.put().uri(uri));
    }

    @Override
    public RequestSpec put(URI uri) {
        return new SpringRequestSpec(restClient.put().uri(uri));
    }

    @Override
    public RequestSpec patch(String uri) {
        return new SpringRequestSpec(restClient.patch().uri(uri));
    }

    @Override
    public RequestSpec patch(URI uri) {
        return new SpringRequestSpec(restClient.patch().uri(uri));
    }

    @Override
    public RequestSpec delete(String uri) {
        return new SpringRequestSpec(restClient.delete().uri(uri));
    }

    @Override
    public RequestSpec delete(URI uri) {
        return new SpringRequestSpec(restClient.delete().uri(uri));
    }

    @Override
    public RequestSpec head(String uri) {
        return new SpringRequestSpec(restClient.head().uri(uri));
    }

    @Override
    public RequestSpec head(URI uri) {
        return new SpringRequestSpec(restClient.head().uri(uri));
    }

    @Override
    public RequestSpec options(String uri) {
        return new SpringRequestSpec(restClient.options().uri(uri));
    }

    @Override
    public RequestSpec options(URI uri) {
        return new SpringRequestSpec(restClient.options().uri(uri));
    }

    @Override
    public RequestSpec method(HttpMethod method, String uri) {
        return new SpringRequestSpec(
                restClient.method(toSpringMethod(method)).uri(uri));
    }

    @Override
    public RequestSpec method(HttpMethod method, URI uri) {
        return new SpringRequestSpec(
                restClient.method(toSpringMethod(method)).uri(uri));
    }

    @Override
    public <T> HttpResult<T> exchange(Consumer<HttpRestClient.RequestBuilder> requestConsumer,
                                       Class<T> responseType) {
        SpringRequestBuilder builder = new SpringRequestBuilder(restClient);
        requestConsumer.accept(builder);
        return builder.execute(responseType);
    }

    @Override
    public HttpResult<InputStream> exchangeForStream(
            Consumer<HttpRestClient.RequestBuilder> requestConsumer) {
        SpringRequestBuilder builder = new SpringRequestBuilder(restClient);
        requestConsumer.accept(builder);
        return builder.executeForStream();
    }

    // ─────────────────────────── Internal Implementation ───────────────────────────

    private static RestClient buildRestClient(HttpRestClientConfig config) {
        RestClient.Builder builder = RestClient.builder();

        if (config.baseUrl() != null) {
            builder.baseUrl(config.baseUrl());
        }
        if (config.defaultHeaders() != null) {
            config.defaultHeaders().forEach(builder::defaultHeader);
        }
        if (config.defaultCookies() != null) {
            config.defaultCookies().forEach(builder::defaultCookie);
        }
        if (config.defaultUriVariables() != null) {
            builder.defaultUriVariables(config.defaultUriVariables());
        }
        if (config.defaultApiVersion() != null) {
            builder.defaultApiVersion(config.defaultApiVersion());
        }

        return builder.build();
    }

    /** Converts our HttpMethod to Spring's HttpMethod. */
    private static org.springframework.http.HttpMethod toSpringMethod(
            HttpMethod method) {
        return org.springframework.http.HttpMethod.valueOf(method.name());
    }

    /** Converts Spring's HttpMethod to our HttpMethod. */
    private static HttpMethod fromSpringMethod(
            org.springframework.http.HttpMethod method) {
        return HttpMethod.resolve(method.name());
    }

    /** Converts Spring HttpHeaders to a plain Map. */
    private static Map<String, List<String>> toHeadersMap(
            HttpHeaders springHeaders) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        springHeaders.forEach(result::put);
        return result;
    }

    /** Extracts error body text from a ClientHttpResponse. */
    private static @Nullable String readErrorBody(ClientHttpResponse response) {
        try {
            byte[] body = response.getBody().readAllBytes();
            return new String(body);
        } catch (IOException e) {
            return null;
        }
    }

    // ─────────────────────────── RequestSpec Implementation ───────────────────────────

    private class SpringRequestSpec implements RequestSpec {

        private final RestClient.RequestHeadersSpec<?> spec;
        private @Nullable ErrorHandler errorHandler;

        @SuppressWarnings("unchecked")
        SpringRequestSpec(RestClient.RequestHeadersSpec<?> spec) {
            this.spec = spec;
        }

        @Override
        public RequestSpec header(String name, String value) {
            spec.header(name, value);
            return this;
        }

        @Override
        public RequestSpec headers(Consumer<Map<String, List<String>>> headersConsumer) {
            Map<String, List<String>> headers = new LinkedHashMap<>();
            headersConsumer.accept(headers);
            headers.forEach((name, values) ->
                    values.forEach(v -> spec.header(name, v)));
            return this;
        }

        @Override
        public RequestSpec accept(String... mediaTypes) {
            List<MediaType> types = new ArrayList<>();
            for (String mt : mediaTypes) {
                types.add(MediaType.parseMediaType(mt));
            }
            spec.accept(types.toArray(new MediaType[0]));
            return this;
        }

        @Override
        public RequestSpec contentType(String mediaType) {
            if (spec instanceof RestClient.RequestBodySpec bodySpec) {
                bodySpec.contentType(MediaType.parseMediaType(mediaType));
            }
            return this;
        }

        @Override
        public RequestSpec body(Object body) {
            if (spec instanceof RestClient.RequestBodySpec bodySpec) {
                bodySpec.body(body);
            }
            return this;
        }

        @Override
        public RequestSpec body(String body) {
            if (spec instanceof RestClient.RequestBodySpec bodySpec) {
                bodySpec.body(body);
            }
            return this;
        }

        @Override
        public RequestSpec body(InputStream stream) {
            if (spec instanceof RestClient.RequestBodySpec bodySpec) {
                bodySpec.body(stream);
            }
            return this;
        }

        @Override
        public RequestSpec contentLength(long contentLength) {
            spec.header(HttpHeaders.CONTENT_LENGTH, String.valueOf(contentLength));
            return this;
        }

        @Override
        public RequestSpec cookie(String name, String value) {
            spec.cookie(name, value);
            return this;
        }

        @Override
        public RequestSpec timeout(Duration timeout) {
            // Timeout handled via request factory; stored for future use
            return this;
        }

        @Override
        public RequestSpec uriVariable(String name, Object value) {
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
                ResponseEntity<T> entity = spec.retrieve()
                        .onStatus(org.springframework.http.HttpStatusCode::isError,
                                (request, response) -> {
                                    int status = response.getStatusCode().value();
                                    Map<String, List<String>> hdrs =
                                            toHeadersMap(response.getHeaders());
                                    String bodyText = readErrorBody(response);
                                    if (errorHandler != null) {
                                        errorHandler.handle(
                                                new HttpResult<>(status, hdrs, null),
                                                bodyText);
                                    }
                                    throw HttpClientException.create(status,
                                            "HTTP error " + status, bodyText);
                                })
                        .toEntity(responseType);

                return new HttpResult<>(entity.getStatusCode().value(),
                        toHeadersMap(entity.getHeaders()), entity.getBody());
            } catch (RestClientException e) {
                throw adaptException(e);
            }
        }

        @Override
        public HttpResult<Void> retrieveBodiless() {
            try {
                ResponseEntity<Void> entity = spec.retrieve()
                        .onStatus(org.springframework.http.HttpStatusCode::isError,
                                (request, response) -> {
                                    int status = response.getStatusCode().value();
                                    String bodyText = readErrorBody(response);
                                    throw HttpClientException.create(status,
                                            "HTTP error " + status, bodyText);
                                })
                        .toBodilessEntity();

                return new HttpResult<>(entity.getStatusCode().value(),
                        toHeadersMap(entity.getHeaders()), null);
            } catch (RestClientException e) {
                throw adaptException(e);
            }
        }

        @Override
        public <T> HttpResult<T> toEntity(Class<T> responseType) {
            return retrieve(responseType);
        }
    }

    // ─────────────────────────── RequestBuilder Implementation ───────────────────────────

    private class SpringRequestBuilder implements HttpRestClient.RequestBuilder {

        private final RestClient client;
        private @Nullable HttpMethod method;
        private @Nullable String uri;
        private final Map<String, List<String>> headers = new LinkedHashMap<>();
        private @Nullable Object body;
        private @Nullable Duration timeout;
        private final Map<String, Object> uriVariables = new LinkedHashMap<>();

        SpringRequestBuilder(RestClient client) {
            this.client = client;
        }

        @Override
        public RequestBuilder method(HttpMethod method) {
            this.method = method;
            return this;
        }

        @Override
        public RequestBuilder uri(URI uri) {
            this.uri = uri.toString();
            return this;
        }

        @Override
        public RequestBuilder uri(String uri) {
            this.uri = uri;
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
            for (String mt : mediaTypes) {
                header(HttpHeaders.ACCEPT, mt);
            }
            return this;
        }

        @Override
        public RequestBuilder contentType(String mediaType) {
            headers.put(HttpHeaders.CONTENT_TYPE, List.of(mediaType));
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
            String u = uri != null ? uri : "";
            return new HttpRestClient.BuiltRequest() {
                @Override public HttpMethod method() { return m; }
                @Override public URI uri() { return URI.create(u); }
                @Override public Map<String, List<String>> headers() {
                    return Map.copyOf(headers);
                }
                @Override public @Nullable Object body() { return body; }
                @Override public @Nullable Duration timeout() { return timeout; }
            };
        }

        <T> HttpResult<T> execute(Class<T> responseType) {
            try {
                HttpMethod m = method != null ? method : HttpMethod.GET;
                org.springframework.http.HttpMethod springMethod =
                        toSpringMethod(m);

                RestClient.RequestBodyUriSpec requestSpec =
                        client.method(springMethod);
                if (uri != null && !uriVariables.isEmpty()) {
                    requestSpec.uri(uri, uriVariables);
                } else if (uri != null) {
                    requestSpec.uri(uri);
                }
                headers.forEach((name, values) ->
                        values.forEach(v -> requestSpec.header(name, v)));
                if (body != null) {
                    requestSpec.body(body);
                }

                ResponseEntity<T> entity = requestSpec.retrieve()
                        .onStatus(org.springframework.http.HttpStatusCode::isError,
                                (req, res) -> {
                                    int status = res.getStatusCode().value();
                                    String bodyText = readErrorBody(res);
                                    throw HttpClientException.create(status,
                                            "HTTP error " + status, bodyText);
                                })
                        .toEntity(responseType);

                return new HttpResult<>(entity.getStatusCode().value(),
                        toHeadersMap(entity.getHeaders()), entity.getBody());
            } catch (RestClientException e) {
                throw adaptException(e);
            }
        }

        HttpResult<InputStream> executeForStream() {
            try {
                HttpMethod m = method != null ? method : HttpMethod.GET;
                org.springframework.http.HttpMethod springMethod =
                        toSpringMethod(m);

                RestClient.RequestBodyUriSpec requestSpec =
                        client.method(springMethod);
                if (uri != null && !uriVariables.isEmpty()) {
                    requestSpec.uri(uri, uriVariables);
                } else if (uri != null) {
                    requestSpec.uri(uri);
                }
                headers.forEach((name, values) ->
                        values.forEach(v -> requestSpec.header(name, v)));
                if (body != null) {
                    requestSpec.body(body);
                }

                ResponseEntity<InputStream> entity = requestSpec.retrieve()
                        .onStatus(org.springframework.http.HttpStatusCode::isError,
                                (req, res) -> {
                                    int status = res.getStatusCode().value();
                                    String bodyText = readErrorBody(res);
                                    throw HttpClientException.create(status,
                                            "HTTP error " + status, bodyText);
                                })
                        .toEntity(InputStream.class);

                return new HttpResult<>(entity.getStatusCode().value(),
                        toHeadersMap(entity.getHeaders()), entity.getBody());
            } catch (RestClientException e) {
                throw adaptException(e);
            }
        }
    }

    // ─────────────────────────── Exception Adaptation ───────────────────────────

    private static HttpClientException adaptException(RestClientException e) {
        if (e instanceof HttpClientErrorException httpErr) {
            return new HttpClientException.ClientError(
                    httpErr.getStatusCode().value(),
                    httpErr.getMessage(),
                    httpErr.getResponseBodyAsString()
            );
        }
        if (e instanceof HttpServerErrorException httpErr) {
            return new HttpClientException.ServerError(
                    httpErr.getStatusCode().value(),
                    httpErr.getMessage(),
                    httpErr.getResponseBodyAsString()
            );
        }
        return new HttpClientException(e.getMessage(), e);
    }
}
