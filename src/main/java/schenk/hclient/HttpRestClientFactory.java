package schenk.hclient;

import schenk.hclient.adapter.JdkHttpRestClientAdapter;
import schenk.hclient.adapter.SpringRestClientAdapter;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/**
 * Factory for creating {@link HttpRestClient} instances.
 *
 * <p>This factory provides a fluent builder API for constructing REST client
 * instances with either a Spring RestClient backend or a native JDK HttpClient
 * backend. It supports automatic backend detection based on classpath
 * availability, as well as explicit backend selection.</p>
 *
 * <h2>Auto-Detection Strategy</h2>
 * <p>When no explicit backend is specified, the factory checks the classpath
 * for Spring Framework's {@code RestClient} class. If found, the Spring
 * backend is used; otherwise, the JDK HttpClient backend is selected. This
 * ensures that applications running in a Spring context automatically benefit
 * from Spring's message conversion and ecosystem integration, while
 * lightweight or standalone applications gracefully fall back to the JDK
 * backend.</p>
 *
 * <h2>Usage Examples</h2>
 * <pre>{@code
 * // Simple auto-detect (prefers Spring if available)
 * HttpRestClient client = HttpRestClientFactory.create().build();
 *
 * // Explicit Spring backend with configuration
 * HttpRestClient client = HttpRestClientFactory.create()
 *     .useSpringBackend()
 *     .baseUrl("https://api.example.com")
 *     .connectTimeout(Duration.ofSeconds(5))
 *     .defaultHeaders(Map.of("Authorization", "Bearer token"))
 *     .build();
 *
 * // Explicit JDK backend with configuration
 * HttpRestClient client = HttpRestClientFactory.create()
 *     .useJdkBackend()
 *     .baseUrl("https://api.example.com")
 *     .connectTimeout(Duration.ofSeconds(5))
 *     .readTimeout(Duration.ofSeconds(30))
 *     .build();
 *
 * // From a pre-built configuration
 * HttpRestClientConfig config = HttpRestClientConfig.builder()
 *     .baseUrl("https://api.example.com")
 *     .connectTimeout(Duration.ofSeconds(10))
 *     .followRedirects(true)
 *     .build();
 * HttpRestClient client = HttpRestClientFactory.create(config);
 * }</pre>
 *
 * @since 1.0.0
 */
public final class HttpRestClientFactory {

    private static final String SPRING_REST_CLIENT_CLASS =
            "org.springframework.web.client.RestClient";

    private HttpRestClientFactory() {
        // Utility class — static methods only
    }

    /**
     * Creates a new factory builder for constructing an {@link HttpRestClient}.
     *
     * @return a new builder instance
     */
    public static Builder create() {
        return new Builder();
    }

    /**
     * Creates an {@link HttpRestClient} from a pre-built configuration.
     * Backend auto-detection applies unless the configuration explicitly
     * forces a backend type.
     *
     * @param config the client configuration
     * @return a new HttpRestClient instance
     */
    public static HttpRestClient create(HttpRestClientConfig config) {
        Objects.requireNonNull(config, "HttpRestClientConfig must not be null");
        return new Builder().fromConfig(config).build();
    }

    /**
     * Creates a default {@link HttpRestClient} with auto-detected backend.
     *
     * @return a new HttpRestClient instance with defaults
     */
    public static HttpRestClient createDefault() {
        return create().build();
    }

    /**
     * Detects whether Spring's RestClient is available on the classpath.
     *
     * @return {@code true} if Spring RestClient is available
     */
    public static boolean isSpringAvailable() {
        try {
            Class.forName(SPRING_REST_CLIENT_CLASS, false, HttpRestClientFactory.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * Detects whether the JDK HttpClient module is available.
     *
     * @return {@code true} if java.net.http is available
     */
    public static boolean isJdkHttpClientAvailable() {
        try {
            Class.forName("java.net.http.HttpClient", false, HttpRestClientFactory.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * Returns the backend type that would be selected by auto-detection.
     *
     * @return the auto-detected backend type
     */
    public static HttpRestClient.BackendType detectBackend() {
        if (isSpringAvailable()) {
            return HttpRestClient.BackendType.SPRING;
        }
        if (isJdkHttpClientAvailable()) {
            return HttpRestClient.BackendType.JDK;
        }
        throw new IllegalStateException(
                "No HTTP client backend available. Neither Spring RestClient "
                + "nor JDK HttpClient could be found on the classpath.");
    }

    /**
     * Fluent builder for constructing {@link HttpRestClient} instances.
     */
    public static class Builder {

        private @Nullable String baseUrl;
        private @Nullable Duration connectTimeout;
        private @Nullable Duration readTimeout;
        private @Nullable Duration requestTimeout;
        private @Nullable Map<String, String> defaultHeaders;
        private @Nullable Map<String, String> defaultCookies;
        private @Nullable Map<String, String> defaultUriVariables;
        private boolean followRedirects = true;
        private boolean compress = true;
        private @Nullable String defaultApiVersion;
        private @Nullable String apiVersionHeader;
        private @Nullable Object objectMapper;
        private HttpRestClient.@Nullable BackendType forcedBackend;

        Builder() {}

        /**
         * Sets the base URL for all requests.
         */
        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        /**
         * Sets the connection timeout.
         */
        public Builder connectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
            return this;
        }

        /**
         * Sets the read timeout (applied per request on the JDK backend).
         */
        public Builder readTimeout(Duration readTimeout) {
            this.readTimeout = readTimeout;
            return this;
        }

        /**
         * Sets the overall request timeout.
         */
        public Builder requestTimeout(Duration requestTimeout) {
            this.requestTimeout = requestTimeout;
            return this;
        }

        /**
         * Sets default headers to include in every request.
         */
        public Builder defaultHeaders(Map<String, String> defaultHeaders) {
            this.defaultHeaders = Map.copyOf(defaultHeaders);
            return this;
        }

        /**
         * Adds a single default header.
         */
        public Builder defaultHeader(String name, String value) {
            if (this.defaultHeaders == null) {
                this.defaultHeaders = new java.util.HashMap<>();
            }
            if (this.defaultHeaders instanceof java.util.HashMap<String, String> mutable) {
                mutable.put(name, value);
            } else {
                Map<String, String> mutable = new java.util.HashMap<>(this.defaultHeaders);
                mutable.put(name, value);
                this.defaultHeaders = mutable;
            }
            return this;
        }

        /**
         * Sets default cookies to include in every request.
         */
        public Builder defaultCookies(Map<String, String> defaultCookies) {
            this.defaultCookies = Map.copyOf(defaultCookies);
            return this;
        }

        /**
         * Sets default URI variables for template expansion.
         */
        public Builder defaultUriVariables(Map<String, String> defaultUriVariables) {
            this.defaultUriVariables = Map.copyOf(defaultUriVariables);
            return this;
        }

        /**
         * Configures whether to follow HTTP redirects.
         */
        public Builder followRedirects(boolean followRedirects) {
            this.followRedirects = followRedirects;
            return this;
        }

        /**
         * Configures whether to request compressed responses.
         */
        public Builder compress(boolean compress) {
            this.compress = compress;
            return this;
        }

        /**
         * Sets the default API version for versioned APIs.
         */
        public Builder defaultApiVersion(String version) {
            this.defaultApiVersion = version;
            return this;
        }

        /**
         * Sets the header name for API version insertion.
         */
        public Builder apiVersionHeader(String headerName) {
            this.apiVersionHeader = headerName;
            return this;
        }

        /**
         * Provides a custom Jackson ObjectMapper for JSON serialization.
         */
        public Builder objectMapper(Object mapper) {
            this.objectMapper = mapper;
            return this;
        }

        /**
         * Forces the use of Spring RestClient as the backend.
         *
         * @return this builder
         * @throws IllegalStateException if Spring RestClient is not on the classpath
         */
        public Builder useSpringBackend() {
            if (!isSpringAvailable()) {
                throw new IllegalStateException(
                        "Spring RestClient is not available on the classpath. "
                        + "Add 'org.springframework:spring-web' as a dependency.");
            }
            this.forcedBackend = HttpRestClient.BackendType.SPRING;
            return this;
        }

        /**
         * Forces the use of the native JDK HttpClient as the backend.
         *
         * @return this builder
         */
        public Builder useJdkBackend() {
            this.forcedBackend = HttpRestClient.BackendType.JDK;
            return this;
        }

        /**
         * Populates this builder from an existing configuration.
         */
        public Builder fromConfig(HttpRestClientConfig config) {
            this.baseUrl = config.baseUrl();
            this.connectTimeout = config.connectTimeout();
            this.readTimeout = config.readTimeout();
            this.requestTimeout = config.requestTimeout();
            this.defaultHeaders = config.defaultHeaders();
            this.defaultCookies = config.defaultCookies();
            this.defaultUriVariables = config.defaultUriVariables();
            this.followRedirects = config.followRedirects();
            this.compress = config.compress();
            this.defaultApiVersion = config.defaultApiVersion();
            this.apiVersionHeader = config.apiVersionHeader();
            this.objectMapper = config.objectMapper();
            this.forcedBackend = config.forcedBackend();
            return this;
        }

        /**
         * Builds the {@link HttpRestClient} instance.
         *
         * @return a new HttpRestClient
         */
        public HttpRestClient build() {
            HttpRestClient.BackendType backend = (forcedBackend != null)
                    ? forcedBackend
                    : detectBackend();

            HttpRestClientConfig config = new HttpRestClientConfig(
                    baseUrl, connectTimeout, readTimeout, requestTimeout,
                    defaultHeaders, defaultCookies, defaultUriVariables,
                    followRedirects, compress, defaultApiVersion,
                    apiVersionHeader, objectMapper, forcedBackend
            );

            return switch (backend) {
                case SPRING -> new SpringRestClientAdapter(config);
                case JDK -> new JdkHttpRestClientAdapter(config);
            };
        }
    }
}
