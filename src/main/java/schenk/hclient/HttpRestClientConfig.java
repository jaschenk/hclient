package schenk.hclient;

import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

/**
 * Immutable configuration for constructing an {@link HttpRestClient}.
 *
 * <p>Use the {@link Builder} to create a configuration instance, which can
 * then be passed to {@link HttpRestClientFactory#create(HttpRestClientConfig)}.</p>
 *
 * @since 1.0.0
 */
public record HttpRestClientConfig(
        @Nullable String baseUrl,
        @Nullable Duration connectTimeout,
        @Nullable Duration readTimeout,
        @Nullable Duration requestTimeout,
        @Nullable Map<String, String> defaultHeaders,
        @Nullable Map<String, String> defaultCookies,
        @Nullable Map<String, String> defaultUriVariables,
        boolean followRedirects,
        boolean compress,
        @Nullable String defaultApiVersion,
        @Nullable String apiVersionHeader,
        @Nullable Object objectMapper,
        HttpRestClient.@Nullable BackendType forcedBackend
) {

    /** Returns a new builder. */
    public static Builder builder() {
        return new Builder();
    }

    /** Returns a default configuration. */
    public static HttpRestClientConfig defaults() {
        return builder().build();
    }

    /**
     * Builder for constructing {@link HttpRestClientConfig} instances.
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

        public Builder baseUrl(String baseUrl) { this.baseUrl = baseUrl; return this; }
        public Builder baseUrl(URI baseUrl) { this.baseUrl = baseUrl.toString(); return this; }
        public Builder connectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; return this; }
        public Builder readTimeout(Duration readTimeout) { this.readTimeout = readTimeout; return this; }
        public Builder requestTimeout(Duration requestTimeout) { this.requestTimeout = requestTimeout; return this; }
        public Builder defaultHeaders(Map<String, String> defaultHeaders) { this.defaultHeaders = Map.copyOf(defaultHeaders); return this; }
        public Builder defaultCookie(String name, String value) {
            this.defaultCookies = (this.defaultCookies != null)
                    ? new java.util.HashMap<>(this.defaultCookies) : new java.util.HashMap<>();
            this.defaultCookies.put(name, value);
            return this;
        }
        public Builder defaultCookies(Map<String, String> defaultCookies) { this.defaultCookies = Map.copyOf(defaultCookies); return this; }
        public Builder defaultUriVariables(Map<String, String> defaultUriVariables) { this.defaultUriVariables = Map.copyOf(defaultUriVariables); return this; }
        public Builder followRedirects(boolean followRedirects) { this.followRedirects = followRedirects; return this; }
        public Builder compress(boolean compress) { this.compress = compress; return this; }
        public Builder defaultApiVersion(String version) { this.defaultApiVersion = version; return this; }
        public Builder apiVersionHeader(String headerName) { this.apiVersionHeader = headerName; return this; }
        public Builder objectMapper(Object mapper) { this.objectMapper = mapper; return this; }
        public Builder forceBackend(HttpRestClient.BackendType backend) { this.forcedBackend = backend; return this; }

        public HttpRestClientConfig build() {
            return new HttpRestClientConfig(
                    baseUrl, connectTimeout, readTimeout, requestTimeout,
                    defaultHeaders, defaultCookies, defaultUriVariables,
                    followRedirects, compress, defaultApiVersion,
                    apiVersionHeader, objectMapper, forcedBackend
            );
        }
    }
}
