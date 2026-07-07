package schenk.hclient;

import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * An immutable record representing the result of an HTTP request execution.
 *
 * <p>Contains the HTTP status code, response headers, and the deserialized
 * response body. The body may be {@code null} if the response has no content
 * (e.g., 204 No Content) or if the response type was {@link Void}.</p>
 *
 * <h2>Usage Examples</h2>
 * <pre>{@code
 * HttpResult<String> result = client.get("https://api.example.com/data")
 *     .retrieve(String.class);
 *
 * int status = result.statusCode();           // 200
 * String body = result.body();                // the response body
 * Map<String, List<String>> headers = result.headers();
 *
 * if (result.isSuccessful()) {
 *     // handle success
 * } else {
 *     // handle error
 * }
 *
 * // With a typed response object
 * HttpResult<User> userResult = client.get("https://api.example.com/users/1")
 *     .accept("application/json")
 *     .retrieve(User.class);
 * User user = userResult.body();
 * }</pre>
 *
 * @param statusCode the HTTP status code (e.g., 200, 404, 500)
 * @param headers    the response headers as an immutable map
 * @param body       the deserialized response body, may be {@code null}
 * @param <T>        the type of the response body
 * @since 1.0.0
 */
public record HttpResult<T>(
        int statusCode,
        Map<String, List<String>> headers,
        @Nullable T body
) {

    /**
     * Compact constructor that validates the status code and makes headers immutable.
     */
    public HttpResult {
        if (statusCode < 0) {
            throw new IllegalArgumentException("HTTP status code must be non-negative: " + statusCode);
        }
        // Make headers immutable
        headers = headers != null ? Map.copyOf(headers) : Map.of();
    }

    /**
     * Returns the HTTP status code as a {@link HttpStatusCode} enum value,
     * or {@code null} if the status code does not map to a known enum constant.
     *
     * @return the status code enum, or {@code null} if unknown
     */
    public @Nullable HttpStatusCode httpStatus() {
        return HttpStatusCode.fromCode(statusCode);
    }

    /**
     * Returns whether the response indicates success (2xx status code).
     *
     * @return {@code true} if the status code is in the 2xx range
     */
    public boolean isSuccessful() {
        return statusCode >= 200 && statusCode < 300;
    }

    /**
     * Returns whether the response is a client error (4xx status code).
     *
     * @return {@code true} if the status code is in the 4xx range
     */
    public boolean isClientError() {
        return statusCode >= 400 && statusCode < 500;
    }

    /**
     * Returns whether the response is a server error (5xx status code).
     *
     * @return {@code true} if the status code is in the 5xx range
     */
    public boolean isServerError() {
        return statusCode >= 500 && statusCode < 600;
    }

    /**
     * Returns whether the response indicates any error (4xx or 5xx).
     *
     * @return {@code true} if the status code is in the 4xx or 5xx range
     */
    public boolean isError() {
        return isClientError() || isServerError();
    }

    /**
     * Returns the first value of the specified header, or {@code null} if
     * the header is not present.
     *
     * @param name the header name (case-insensitive)
     * @return the first header value, or {@code null}
     */
    public @Nullable String headerValue(String name) {
        List<String> values = headerValues(name);
        return values.isEmpty() ? null : values.getFirst();
    }

    /**
     * Returns all values for the specified header, or an empty list if
     * the header is not present.
     *
     * @param name the header name (case-insensitive)
     * @return the list of header values, never {@code null}
     */
    public List<String> headerValues(String name) {
        for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(name)) {
                return entry.getValue();
            }
        }
        return List.of();
    }

    /**
     * Returns the Content-Type header value, or {@code null} if not set.
     *
     * @return the content type, or {@code null}
     */
    public @Nullable String contentType() {
        return headerValue("Content-Type");
    }

    /**
     * Creates a new {@code HttpResult} with a different body type by applying
     * a transformation function to the current body.
     *
     * @param transformer the transformation function
     * @param <R>         the new body type
     * @return a new HttpResult with the transformed body
     */
    public <R> HttpResult<R> map(java.util.function.Function<@Nullable T, @Nullable R> transformer) {
        return new HttpResult<>(statusCode, headers, transformer.apply(body));
    }

    /**
     * Creates a bodiless variant of this result (body set to {@code null}).
     *
     * @return a new HttpResult with no body
     */
    public HttpResult<Void> toBodiless() {
        return new HttpResult<>(statusCode, headers, null);
    }

    /**
     * Creates a stream variant of this result, replacing the body with an
     * {@link InputStream}. This is useful when the original result carries
     * a stream body.
     *
     * @param streamBody the input stream body
     * @return a new HttpResult with the stream as body
     */
    public HttpResult<InputStream> withStreamBody(InputStream streamBody) {
        return new HttpResult<>(statusCode, headers, streamBody);
    }

    /**
     * Convenience factory for creating a success result (200 OK).
     *
     * @param body    the response body
     * @param headers the response headers
     * @param <T>     the body type
     * @return a new HttpResult with status 200
     */
    public static <T> HttpResult<T> ok(@Nullable T body, Map<String, List<String>> headers) {
        return new HttpResult<>(200, headers, body);
    }

    /**
     * Convenience factory for creating an error result.
     *
     * @param statusCode the error status code
     * @param headers    the response headers
     * @param <T>        the body type
     * @return a new HttpResult with the given error status
     */
    public static <T> HttpResult<T> error(int statusCode, Map<String, List<String>> headers) {
        return new HttpResult<>(statusCode, headers, null);
    }
}
