package schenk.hclient;

/**
 * Enumeration of HTTP methods supported by the REST client abstraction.
 *
 * <p>Each constant corresponds to a standard HTTP method as defined by
 * RFC 9110. This enum is used uniformly across both the Spring RestClient
 * and JDK HttpClient backends.</p>
 *
 * @since 1.0.0
 */
public enum HttpMethod {

    /** HTTP GET method */
    GET,

    /** HTTP HEAD method */
    HEAD,

    /** HTTP POST method */
    POST,

    /** HTTP PUT method */
    PUT,

    /** HTTP PATCH method */
    PATCH,

    /** HTTP DELETE method */
    DELETE,

    /** HTTP OPTIONS method */
    OPTIONS,

    /** HTTP TRACE method */
    TRACE;

    /**
     * Resolves an {@code HttpMethod} from a string value, case-insensitively.
     *
     * @param value the HTTP method name (e.g., "GET", "post")
     * @return the matching HttpMethod
     * @throws IllegalArgumentException if the value does not match any method
     */
    public static HttpMethod resolve(String value) {
        for (HttpMethod method : values()) {
            if (method.name().equalsIgnoreCase(value)) {
                return method;
            }
        }
        throw new IllegalArgumentException("Unknown HTTP method: " + value);
    }
}
