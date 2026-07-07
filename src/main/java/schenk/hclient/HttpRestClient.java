package schenk.hclient;

import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A unified REST client abstraction that abstracts over either
 * Spring Framework's {@code RestClient} or the native JDK's {@code java.net.http.HttpClient}.
 *
 * <p>This interface provides a fluent, consistent API for performing HTTP requests
 * regardless of the underlying HTTP engine. Users can create instances via
 * {@link HttpRestClientFactory} and configure the backend strategy (Spring or JDK)
 * at construction time, then use this single API throughout their application.</p>
 *
 * <h2>Creating a Client</h2>
 * <pre>{@code
 * // Auto-detect backend (prefers Spring if available, falls back to JDK)
 * HttpRestClient client = HttpRestClientFactory.create().build();
 *
 * // Explicitly choose Spring RestClient backend
 * HttpRestClient client = HttpRestClientFactory.create()
 *     .useSpringBackend()
 *     .baseUrl("https://api.example.com")
 *     .build();
 *
 * // Explicitly choose native JDK HttpClient backend
 * HttpRestClient client = HttpRestClientFactory.create()
 *     .useJdkBackend()
 *     .connectTimeout(Duration.ofSeconds(10))
 *     .build();
 * }</pre>
 *
 * <h2>Making Requests</h2>
 * <pre>{@code
 * // Simple GET
 * HttpResult<String> result = client.get("https://example.com/api/users")
 *     .header("Accept", "application/json")
 *     .retrieve(String.class);
 *
 * // POST with body
 * HttpResult<User> created = client.post("https://example.com/api/users")
 *     .contentType("application/json")
 *     .body(new User("Alice", "alice@example.com"))
 *     .retrieve(User.class);
 *
 * // Exchange with full response access
 * HttpResult<String> response = client.exchange(builder -> builder
 *     .method(HttpMethod.GET)
 *     .uri(URI.create("https://example.com/api/data"))
 *     .header("Authorization", "Bearer token")
 *     .build(), String.class);
 * }</pre>
 *
 * @since 1.0.0
 */
public interface HttpRestClient {

    /**
     * Begins a GET request to the specified URI.
     *
     * @param uri the target URI (may include URI template variables)
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec get(String uri);

    /**
     * Begins a GET request to the specified URI.
     *
     * @param uri the target URI
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec get(URI uri);

    /**
     * Begins a POST request to the specified URI.
     *
     * @param uri the target URI (may include URI template variables)
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec post(String uri);

    /**
     * Begins a POST request to the specified URI.
     *
     * @param uri the target URI
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec post(URI uri);

    /**
     * Begins a PUT request to the specified URI.
     *
     * @param uri the target URI (may include URI template variables)
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec put(String uri);

    /**
     * Begins a PUT request to the specified URI.
     *
     * @param uri the target URI
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec put(URI uri);

    /**
     * Begins a PATCH request to the specified URI.
     *
     * @param uri the target URI (may include URI template variables)
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec patch(String uri);

    /**
     * Begins a PATCH request to the specified URI.
     *
     * @param uri the target URI
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec patch(URI uri);

    /**
     * Begins a DELETE request to the specified URI.
     *
     * @param uri the target URI (may include URI template variables)
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec delete(String uri);

    /**
     * Begins a DELETE request to the specified URI.
     *
     * @param uri the target URI
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec delete(URI uri);

    /**
     * Begins a HEAD request to the specified URI.
     *
     * @param uri the target URI (may include URI template variables)
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec head(String uri);

    /**
     * Begins a HEAD request to the specified URI.
     *
     * @param uri the target URI
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec head(URI uri);

    /**
     * Begins an OPTIONS request to the specified URI.
     *
     * @param uri the target URI (may include URI template variables)
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec options(String uri);

    /**
     * Begins an OPTIONS request to the specified URI.
     *
     * @param uri the target URI
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec options(URI uri);

    /**
     * Begins a request with a custom HTTP method to the specified URI.
     *
     * @param method the HTTP method to use
     * @param uri the target URI (may include URI template variables)
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec method(HttpMethod method, String uri);

    /**
     * Begins a request with a custom HTTP method to the specified URI.
     *
     * @param method the HTTP method to use
     * @param uri the target URI
     * @return a mutable request builder for configuring and executing the request
     */
    RequestSpec method(HttpMethod method, URI uri);

    /**
     * Performs a fully customizable HTTP exchange, providing a callback-based
     * approach to configure the request and returning the full response result.
     *
     * <p>This is the most flexible way to perform a request, giving full control
     * over request construction and response handling.</p>
     *
     * @param requestConsumer a consumer that receives a {@link RequestBuilder} to
     *                        configure the request method, URI, headers, and body
     * @param responseType    the expected response body type
     * @param <T>             the response body type
     * @return the HTTP result containing status, headers, and deserialized body
     */
    <T> HttpResult<T> exchange(Consumer<RequestBuilder> requestConsumer, Class<T> responseType);

    /**
     * Performs a fully customizable HTTP exchange returning the response as
     * an {@link InputStream} for streaming consumption. The caller is responsible
     * for closing the stream.
     *
     * @param requestConsumer a consumer that receives a {@link RequestBuilder} to
     *                        configure the request
     * @return the HTTP result containing status, headers, and the response body stream
     */
    HttpResult<InputStream> exchangeForStream(Consumer<RequestBuilder> requestConsumer);

    /**
     * Returns the backend type this client is using.
     *
     * @return the backend type (SPRING or JDK)
     */
    BackendType getBackendType();

    /**
     * Identifies which HTTP backend engine is being used.
     */
    enum BackendType {
        /** Spring Framework's RestClient */
        SPRING,
        /** Native JDK java.net.http.HttpClient */
        JDK
    }

    /**
     * A mutable request specification for configuring and executing an HTTP request.
     *
     * <p>Instances of this interface are obtained from one of the HTTP method
     * entry points on {@link HttpRestClient} (e.g., {@link #get(String)}).
     * Configure the request by calling methods like {@link #header(String, String)},
     * {@link #body(Object)}, etc., and then execute with one of the terminal
     * operations: {@link #retrieve(Class)}, {@link #retrieveBodiless()},
     * or {@link #toEntity(Class)}.</p>
     */
    interface RequestSpec {

        /**
         * Adds a single header to the request.
         *
         * @param name  the header name
         * @param value the header value
         * @return this request spec for chaining
         */
        RequestSpec header(String name, String value);

        /**
         * Adds multiple headers using a consumer callback.
         *
         * @param headersConsumer consumer that receives a mutable headers map
         * @return this request spec for chaining
         */
        RequestSpec headers(Consumer<Map<String, List<String>>> headersConsumer);

        /**
         * Sets the Accept header media types.
         *
         * @param mediaTypes the acceptable media types (e.g., "application/json")
         * @return this request spec for chaining
         */
        RequestSpec accept(String... mediaTypes);

        /**
         * Sets the Content-Type header.
         *
         * @param mediaType the content media type (e.g., "application/json")
         * @return this request spec for chaining
         */
        RequestSpec contentType(String mediaType);

        /**
         * Sets the request body. The body will be serialized according to the
         * Content-Type header and the backend's configured message converters
         * (for Spring) or JSON serialization (for JDK).
         *
         * @param body the request body object
         * @return this request spec for chaining
         */
        RequestSpec body(Object body);

        /**
         * Sets the request body as a raw string.
         *
         * @param body the raw string body
         * @return this request spec for chaining
         */
        RequestSpec body(String body);

        /**
         * Sets the request body from an {@link InputStream}.
         * Only supported by the exchange method; not all backends support
         * stream bodies on all methods.
         *
         * @param stream the input stream to use as the request body
         * @return this request spec for chaining
         */
        RequestSpec body(InputStream stream);

        /**
         * Sets the content length for the request body.
         *
         * @param contentLength the content length in bytes
         * @return this request spec for chaining
         */
        RequestSpec contentLength(long contentLength);

        /**
         * Adds a cookie to the request.
         *
         * @param name  the cookie name
         * @param value the cookie value
         * @return this request spec for chaining
         */
        RequestSpec cookie(String name, String value);

        /**
         * Sets the request timeout overriding the client default.
         *
         * @param timeout the request timeout duration
         * @return this request spec for chaining
         */
        RequestSpec timeout(Duration timeout);

        /**
         * Adds a URI variable for template expansion.
         *
         * @param name  the variable name
         * @param value the variable value
         * @return this request spec for chaining
         */
        RequestSpec uriVariable(String name, Object value);

        /**
         * Adds multiple URI variables for template expansion.
         *
         * @param variables the URI variables map
         * @return this request spec for chaining
         */
        RequestSpec uriVariables(Map<String, Object> variables);

        /**
         * Registers a custom error handler for this request.
         * Overrides the client's default error handling.
         *
         * @param errorHandler the error handler to use
         * @return this request spec for chaining
         */
        RequestSpec errorHandler(ErrorHandler errorHandler);

        /**
         * Terminal operation: retrieves the response and deserializes the body
         * to the specified type.
         *
         * @param responseType the expected response body type
         * @param <T>          the response body type
         * @return the HTTP result containing status, headers, and deserialized body
         * @throws HttpClientException if the response indicates an error and
         *                              no custom error handler handles it
         */
        <T> HttpResult<T> retrieve(Class<T> responseType);

        /**
         * Terminal operation: retrieves the response as a bodiless entity,
         * returning only the status code and headers.
         *
         * @return the HTTP result with no body
         * @throws HttpClientException if the response indicates an error
         */
        HttpResult<Void> retrieveBodiless();

        /**
         * Terminal operation: retrieves the full response entity including
         * status, headers, and deserialized body.
         *
         * <p>This is equivalent to {@link #retrieve(Class)} but the naming
         * emphasizes that the full entity (with headers and status) is returned.</p>
         *
         * @param responseType the expected response body type
         * @param <T>          the response body type
         * @return the HTTP result containing status, headers, and deserialized body
         */
        <T> HttpResult<T> toEntity(Class<T> responseType);
    }

    /**
     * A builder for constructing a fully customized HTTP request.
     * Used with the {@link #exchange(Consumer, Class)} method.
     */
    interface RequestBuilder {

        /**
         * Sets the HTTP method.
         *
         * @param method the HTTP method
         * @return this builder
         */
        RequestBuilder method(HttpMethod method);

        /**
         * Sets the request URI.
         *
         * @param uri the request URI
         * @return this builder
         */
        RequestBuilder uri(URI uri);

        /**
         * Sets the request URI from a string template.
         *
         * @param uri the request URI template
         * @return this builder
         */
        RequestBuilder uri(String uri);

        /**
         * Adds a header.
         *
         * @param name  the header name
         * @param value the header value
         * @return this builder
         */
        RequestBuilder header(String name, String value);

        /**
         * Adds multiple headers.
         *
         * @param headersConsumer consumer receiving a mutable headers map
         * @return this builder
         */
        RequestBuilder headers(Consumer<Map<String, List<String>>> headersConsumer);

        /**
         * Sets the Accept header.
         *
         * @param mediaTypes acceptable media types
         * @return this builder
         */
        RequestBuilder accept(String... mediaTypes);

        /**
         * Sets the Content-Type header.
         *
         * @param mediaType the content type
         * @return this builder
         */
        RequestBuilder contentType(String mediaType);

        /**
         * Sets the request body.
         *
         * @param body the request body object
         * @return this builder
         */
        RequestBuilder body(@Nullable Object body);

        /**
         * Sets the request timeout.
         *
         * @param timeout the request timeout
         * @return this builder
         */
        RequestBuilder timeout(Duration timeout);

        /**
         * Adds a URI variable for template expansion.
         *
         * @param name  the variable name
         * @param value the variable value
         * @return this builder
         */
        RequestBuilder uriVariable(String name, Object value);

        /**
         * Adds multiple URI variables for template expansion.
         *
         * @param variables the URI variables
         * @return this builder
         */
        RequestBuilder uriVariables(Map<String, Object> variables);

        /**
         * Builds an immutable request specification from this builder's state.
         *
         * @return the built request specification
         */
        BuiltRequest build();
    }

    /**
     * An immutable, fully-specified HTTP request built by a {@link RequestBuilder}.
     */
    interface BuiltRequest {

        /**
         * Returns the HTTP method.
         */
        HttpMethod method();

        /**
         * Returns the target URI.
         */
        URI uri();

        /**
         * Returns the request headers.
         */
        Map<String, List<String>> headers();

        /**
         * Returns the request body, or {@code null} if no body is set.
         */
        @Nullable Object body();

        /**
         * Returns the request timeout, or {@code null} if not set.
         */
        @Nullable Duration timeout();
    }

    /**
     * Functional interface for handling HTTP error responses.
     */
    @FunctionalInterface
    interface ErrorHandler {

        /**
         * Handles an HTTP error response. Implementations may throw an exception,
         * return an alternative result, or take other action.
         *
         * @param result the HTTP result containing the error status and headers
         * @param body   the raw response body string (may be empty)
         * @throws HttpClientException if the handler decides to propagate the error
         */
        void handle(HttpResult<Void> result, @Nullable String body) throws HttpClientException;
    }
}
