package schenk.hclient;

import org.jspecify.annotations.Nullable;

/**
 * Exception hierarchy for HTTP client errors thrown by the REST client abstraction.
 *
 * <p>This class serves as the base exception for all errors produced by
 * both the Spring RestClient and JDK HttpClient backends. Subclasses
 * provide more specific error categories aligned with HTTP status code
 * ranges (4xx client errors, 5xx server errors).</p>
 *
 * <h2>Exception Mapping</h2>
 * <ul>
 *   <li>Spring backend: Catches {@code RestClientException} and wraps/adapts it
 *       to this hierarchy</li>
 *   <li>JDK backend: Produces these exceptions directly based on HTTP response
 *       status codes or I/O failures</li>
 * </ul>
 *
 * @since 1.0.0
 */
public class HttpClientException extends RuntimeException {

    private final @Nullable Integer statusCode;
    private final @Nullable String responseBody;

    /**
     * Constructs an exception with a message.
     *
     * @param message the error message
     */
    public HttpClientException(String message) {
        super(message);
        this.statusCode = null;
        this.responseBody = null;
    }

    /**
     * Constructs an exception with a message and cause.
     *
     * @param message the error message
     * @param cause   the underlying cause
     */
    public HttpClientException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = null;
        this.responseBody = null;
    }

    /**
     * Constructs an exception with status code, message, and response body.
     *
     * @param statusCode   the HTTP status code
     * @param message      the error message
     * @param responseBody the raw response body (may be null)
     */
    public HttpClientException(int statusCode, String message, @Nullable String responseBody) {
        super(message);
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    /**
     * Constructs an exception with status code, message, response body, and cause.
     *
     * @param statusCode   the HTTP status code
     * @param message      the error message
     * @param responseBody the raw response body (may be null)
     * @param cause        the underlying cause
     */
    public HttpClientException(int statusCode, String message, @Nullable String responseBody, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    /**
     * Returns the HTTP status code associated with this exception, or {@code null}
     * if no status code is available (e.g., a connection failure).
     *
     * @return the HTTP status code, or {@code null}
     */
    public @Nullable Integer getStatusCode() {
        return statusCode;
    }

    /**
     * Returns the raw response body associated with this exception, or {@code null}
     * if no response body is available.
     *
     * @return the raw response body string, or {@code null}
     */
    public @Nullable String getResponseBody() {
        return responseBody;
    }

    /**
     * Returns whether this exception has an associated HTTP status code.
     *
     * @return {@code true} if a status code is present
     */
    public boolean hasStatusCode() {
        return statusCode != null;
    }

    /**
     * Exception for HTTP 4xx client errors.
     */
    public static class ClientError extends HttpClientException {

        /**
         * Constructs a client error exception.
         *
         * @param statusCode   the 4xx status code
         * @param message      the error message
         * @param responseBody the response body
         */
        public ClientError(int statusCode, String message, @Nullable String responseBody) {
            super(statusCode, message, responseBody);
            if (statusCode < 400 || statusCode >= 500) {
                throw new IllegalArgumentException("ClientError requires a 4xx status code: " + statusCode);
            }
        }

        /**
         * Constructs a client error exception with a cause.
         */
        public ClientError(int statusCode, String message, @Nullable String responseBody, Throwable cause) {
            super(statusCode, message, responseBody, cause);
            if (statusCode < 400 || statusCode >= 500) {
                throw new IllegalArgumentException("ClientError requires a 4xx status code: " + statusCode);
            }
        }
    }

    /**
     * Exception for HTTP 5xx server errors.
     */
    public static class ServerError extends HttpClientException {

        /**
         * Constructs a server error exception.
         *
         * @param statusCode   the 5xx status code
         * @param message      the error message
         * @param responseBody the response body
         */
        public ServerError(int statusCode, String message, @Nullable String responseBody) {
            super(statusCode, message, responseBody);
            if (statusCode < 500 || statusCode >= 600) {
                throw new IllegalArgumentException("ServerError requires a 5xx status code: " + statusCode);
            }
        }

        /**
         * Constructs a server error exception with a cause.
         */
        public ServerError(int statusCode, String message, @Nullable String responseBody, Throwable cause) {
            super(statusCode, message, responseBody, cause);
            if (statusCode < 500 || statusCode >= 600) {
                throw new IllegalArgumentException("ServerError requires a 5xx status code: " + statusCode);
            }
        }
    }

    /**
     * Exception for connection failures, timeouts, and I/O errors that
     * occur before an HTTP response is received.
     */
    public static class ConnectionError extends HttpClientException {

        /**
         * Constructs a connection error with a message and cause.
         *
         * @param message the error message
         * @param cause   the underlying I/O cause
         */
        public ConnectionError(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Exception for serialization/deserialization failures.
     */
    public static class SerializationError extends HttpClientException {

        /**
         * Constructs a serialization error with a message and cause.
         *
         * @param message the error message
         * @param cause   the underlying cause
         */
        public SerializationError(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Creates the appropriate subtype of HttpClientException based on the
     * status code. Returns a {@link ClientError} for 4xx codes or a
     * {@link ServerError} for 5xx codes.
     *
     * @param statusCode   the HTTP status code
     * @param message      the error message
     * @param responseBody the response body (may be null)
     * @return the appropriate exception subtype
     */
    public static HttpClientException create(int statusCode, String message, @Nullable String responseBody) {
        if (statusCode >= 400 && statusCode < 500) {
            return new ClientError(statusCode, message, responseBody);
        } else if (statusCode >= 500 && statusCode < 600) {
            return new ServerError(statusCode, message, responseBody);
        }
        return new HttpClientException(statusCode, message, responseBody);
    }
}
