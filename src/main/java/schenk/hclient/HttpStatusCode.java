package schenk.hclient;

import org.jspecify.annotations.Nullable;

/**
 * Enumeration of common HTTP status codes, aligned with RFC 9110 semantics
 * as adopted by Spring Framework 7.x.
 *
 * <p>This enumeration provides a type-safe way to reference well-known
 * HTTP status codes, complementing the raw integer status code available
 * in {@link HttpResult#statusCode()}.</p>
 *
 * @since 1.0.0
 */
public enum HttpStatusCode {

    // 1xx Informational
    CONTINUE(100),
    SWITCHING_PROTOCOLS(101),
    PROCESSING(102),
    EARLY_HINTS(103),

    // 2xx Success
    OK(200),
    CREATED(201),
    ACCEPTED(202),
    NON_AUTHORITATIVE_INFORMATION(203),
    NO_CONTENT(204),
    RESET_CONTENT(205),
    PARTIAL_CONTENT(206),
    MULTI_STATUS(207),
    ALREADY_REPORTED(208),
    IM_USED(226),

    // 3xx Redirection
    MULTIPLE_CHOICES(300),
    MOVED_PERMANENTLY(301),
    FOUND(302),
    SEE_OTHER(303),
    NOT_MODIFIED(304),
    TEMPORARY_REDIRECT(307),
    PERMANENT_REDIRECT(308),

    // 4xx Client Error
    BAD_REQUEST(400),
    UNAUTHORIZED(401),
    PAYMENT_REQUIRED(402),
    FORBIDDEN(403),
    NOT_FOUND(404),
    METHOD_NOT_ALLOWED(405),
    NOT_ACCEPTABLE(406),
    PROXY_AUTHENTICATION_REQUIRED(407),
    REQUEST_TIMEOUT(408),
    CONFLICT(409),
    GONE(410),
    LENGTH_REQUIRED(411),
    PRECONDITION_FAILED(412),
    CONTENT_TOO_LARGE(413),
    URI_TOO_LONG(414),
    UNSUPPORTED_MEDIA_TYPE(415),
    RANGE_NOT_SATISFIABLE(416),
    EXPECTATION_FAILED(417),
    MISDIRECTED_REQUEST(421),
    UNPROCESSABLE_CONTENT(422),
    LOCKED(423),
    FAILED_DEPENDENCY(424),
    TOO_EARLY(425),
    UPGRADE_REQUIRED(426),
    PRECONDITION_REQUIRED(428),
    TOO_MANY_REQUESTS(429),
    REQUEST_HEADER_FIELDS_TOO_LARGE(431),
    UNAVAILABLE_FOR_LEGAL_REASONS(451),

    // 5xx Server Error
    INTERNAL_SERVER_ERROR(500),
    NOT_IMPLEMENTED(501),
    BAD_GATEWAY(502),
    SERVICE_UNAVAILABLE(503),
    GATEWAY_TIMEOUT(504),
    HTTP_VERSION_NOT_SUPPORTED(505),
    VARIANT_ALSO_NEGOTIATES(506),
    INSUFFICIENT_STORAGE(507),
    LOOP_DETECTED(508),
    NOT_EXTENDED(510),
    NETWORK_AUTHENTICATION_REQUIRED(511);

    private final int code;

    HttpStatusCode(int code) {
        this.code = code;
    }

    /**
     * Returns the numeric status code.
     *
     * @return the integer status code
     */
    public int code() {
        return code;
    }

    /**
     * Returns whether this status code is in the 1xx (Informational) range.
     */
    public boolean is1xxInformational() {
        return code >= 100 && code < 200;
    }

    /**
     * Returns whether this status code is in the 2xx (Success) range.
     */
    public boolean is2xxSuccessful() {
        return code >= 200 && code < 300;
    }

    /**
     * Returns whether this status code is in the 3xx (Redirection) range.
     */
    public boolean is3xxRedirection() {
        return code >= 300 && code < 400;
    }

    /**
     * Returns whether this status code is in the 4xx (Client Error) range.
     */
    public boolean is4xxClientError() {
        return code >= 400 && code < 500;
    }

    /**
     * Returns whether this status code is in the 5xx (Server Error) range.
     */
    public boolean is5xxServerError() {
        return code >= 500 && code < 600;
    }

    /**
     * Returns whether this status code represents an error (4xx or 5xx).
     */
    public boolean isError() {
        return is4xxClientError() || is5xxServerError();
    }

    /**
     * Resolves an {@code HttpStatusCode} from a numeric code.
     *
     * @param code the numeric HTTP status code
     * @return the matching enum constant, or {@code null} if no match
     */
    public static @Nullable HttpStatusCode fromCode(int code) {
        for (HttpStatusCode status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }
}
