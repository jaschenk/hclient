package schenk.hclient;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for core model types: {@link HttpResult}, {@link HttpMethod},
 * {@link HttpStatusCode}, {@link HttpClientException}, and {@link HttpRestClientConfig}.
 */
@DisplayName("Core Model Types")
class ModelTest {

    @Nested
    @DisplayName("HttpResult")
    class HttpResultTest {

        @Test
        @DisplayName("should create a successful result")
        void shouldCreateSuccessfulResult() {
            HttpResult<String> result = new HttpResult<>(200, Map.of("Content-Type", List.of("application/json")), "Hello");

            assertEquals(200, result.statusCode());
            assertEquals("Hello", result.body());
            assertTrue(result.isSuccessful());
            assertFalse(result.isError());
            assertFalse(result.isClientError());
            assertFalse(result.isServerError());
        }

        @Test
        @DisplayName("should detect client error")
        void shouldDetectClientError() {
            HttpResult<Void> result = new HttpResult<>(404, Map.of(), null);

            assertTrue(result.isClientError());
            assertTrue(result.isError());
            assertFalse(result.isSuccessful());
        }

        @Test
        @DisplayName("should detect server error")
        void shouldDetectServerError() {
            HttpResult<Void> result = new HttpResult<>(503, Map.of(), null);

            assertTrue(result.isServerError());
            assertTrue(result.isError());
        }

        @Test
        @DisplayName("should return header values case-insensitively")
        void shouldReturnHeaderValuesCaseInsensitive() {
            HttpResult<String> result = new HttpResult<>(200,
                    Map.of("Content-Type", List.of("text/plain"), "X-Custom", List.of("v1", "v2")),
                    "body");

            assertEquals("text/plain", result.headerValue("content-type"));
            assertEquals("text/plain", result.headerValue("Content-Type"));
            assertEquals("v1", result.headerValue("X-Custom"));
            assertEquals(List.of("v1", "v2"), result.headerValues("x-custom"));
            assertNull(result.headerValue("nonexistent"));
        }

        @Test
        @DisplayName("should return null body for Void type")
        void shouldReturnNullBodyForVoid() {
            HttpResult<Void> result = new HttpResult<>(204, Map.of(), null);
            assertNull(result.body());
        }

        @Test
        @DisplayName("should map body to different type")
        void shouldMapBody() {
            HttpResult<String> result = new HttpResult<>(200, Map.of(), "42");
            HttpResult<Integer> mapped = result.map(Integer::parseInt);
            assertEquals(42, mapped.body());
            assertEquals(200, mapped.statusCode());
        }

        @Test
        @DisplayName("should create bodiless variant")
        void shouldCreateBodiless() {
            HttpResult<String> result = new HttpResult<>(200, Map.of(), "body");
            HttpResult<Void> bodiless = result.toBodiless();
            assertNull(bodiless.body());
            assertEquals(200, bodiless.statusCode());
        }

        @Test
        @DisplayName("should create ok and error factory results")
        void shouldCreateFactoryResults() {
            HttpResult<String> ok = HttpResult.ok("test", Map.of());
            assertTrue(ok.isSuccessful());

            HttpResult<String> err = HttpResult.error(500, Map.of());
            assertTrue(err.isServerError());
        }

        @Test
        @DisplayName("should reject negative status codes")
        void shouldRejectNegativeStatusCodes() {
            assertThrows(IllegalArgumentException.class, () -> new HttpResult<>(-1, Map.of(), null));
        }

        @Test
        @DisplayName("should make headers immutable")
        void shouldMakeHeadersImmutable() {
            Map<String, List<String>> mutable = new java.util.HashMap<>();
            mutable.put("X-Test", new java.util.ArrayList<>(List.of("val")));
            HttpResult<String> result = new HttpResult<>(200, mutable, "body");

            // The internal copy should be immutable
            assertThrows(UnsupportedOperationException.class,
                    () -> result.headers().put("new", List.of("val")));
        }

        @Test
        @DisplayName("should resolve httpStatus enum")
        void shouldResolveHttpStatus() {
            HttpResult<String> result = new HttpResult<>(200, Map.of(), "ok");
            assertEquals(HttpStatusCode.OK, result.httpStatus());

            HttpResult<String> result404 = new HttpResult<>(404, Map.of(), "not found");
            assertEquals(HttpStatusCode.NOT_FOUND, result404.httpStatus());

            HttpResult<String> result999 = new HttpResult<>(999, Map.of(), "unknown");
            assertNull(result999.httpStatus());
        }
    }

    @Nested
    @DisplayName("HttpMethod")
    class HttpMethodTest {

        @Test
        @DisplayName("should resolve all standard methods")
        void shouldResolveStandardMethods() {
            assertEquals(HttpMethod.GET, HttpMethod.resolve("GET"));
            assertEquals(HttpMethod.POST, HttpMethod.resolve("post"));
            assertEquals(HttpMethod.PUT, HttpMethod.resolve("Put"));
            assertEquals(HttpMethod.DELETE, HttpMethod.resolve("DELETE"));
            assertEquals(HttpMethod.PATCH, HttpMethod.resolve("PATCH"));
            assertEquals(HttpMethod.HEAD, HttpMethod.resolve("HEAD"));
            assertEquals(HttpMethod.OPTIONS, HttpMethod.resolve("OPTIONS"));
            assertEquals(HttpMethod.TRACE, HttpMethod.resolve("TRACE"));
        }

        @Test
        @DisplayName("should reject unknown methods")
        void shouldRejectUnknownMethods() {
            assertThrows(IllegalArgumentException.class, () -> HttpMethod.resolve("UNKNOWN"));
        }
    }

    @Nested
    @DisplayName("HttpStatusCode")
    class HttpStatusCodeTest {

        @Test
        @DisplayName("should have correct codes")
        void shouldHaveCorrectCodes() {
            assertEquals(200, HttpStatusCode.OK.code());
            assertEquals(201, HttpStatusCode.CREATED.code());
            assertEquals(404, HttpStatusCode.NOT_FOUND.code());
            assertEquals(500, HttpStatusCode.INTERNAL_SERVER_ERROR.code());
        }

        @Test
        @DisplayName("should classify status families")
        void shouldClassifyStatusFamilies() {
            assertTrue(HttpStatusCode.OK.is2xxSuccessful());
            assertTrue(HttpStatusCode.MOVED_PERMANENTLY.is3xxRedirection());
            assertTrue(HttpStatusCode.BAD_REQUEST.is4xxClientError());
            assertTrue(HttpStatusCode.INTERNAL_SERVER_ERROR.is5xxServerError());
            assertTrue(HttpStatusCode.NOT_FOUND.isError());
        }

        @Test
        @DisplayName("should resolve from code")
        void shouldResolveFromCode() {
            assertEquals(HttpStatusCode.OK, HttpStatusCode.fromCode(200));
            assertEquals(HttpStatusCode.NOT_FOUND, HttpStatusCode.fromCode(404));
            assertNull(HttpStatusCode.fromCode(999));
        }
    }

    @Nested
    @DisplayName("HttpClientException")
    class HttpClientExceptionTest {

        @Test
        @DisplayName("should create client error for 4xx")
        void shouldCreateClientError() {
            HttpClientException ex = HttpClientException.create(404, "Not found", "body text");
            assertInstanceOf(HttpClientException.ClientError.class, ex);
            assertEquals(404, ex.getStatusCode());
            assertEquals("body text", ex.getResponseBody());
        }

        @Test
        @DisplayName("should create server error for 5xx")
        void shouldCreateServerError() {
            HttpClientException ex = HttpClientException.create(500, "Server error", null);
            assertInstanceOf(HttpClientException.ServerError.class, ex);
            assertEquals(500, ex.getStatusCode());
        }

        @Test
        @DisplayName("should create base exception for other codes")
        void shouldCreateBaseException() {
            HttpClientException ex = HttpClientException.create(302, "Redirect", null);
            assertEquals(302, ex.getStatusCode());
        }

        @Test
        @DisplayName("should create connection error with cause")
        void shouldCreateConnectionError() {
            IOException cause = new IOException("timeout");
            HttpClientException.ConnectionError ex = new HttpClientException.ConnectionError("Connection failed", cause);
            assertEquals("Connection failed", ex.getMessage());
            assertEquals(cause, ex.getCause());
            assertFalse(ex.hasStatusCode());
        }

        @Test
        @DisplayName("should create serialization error with cause")
        void shouldCreateSerializationError() {
            HttpClientException.SerializationError ex =
                    new HttpClientException.SerializationError("Parse failed", new RuntimeException());
            assertNull(ex.getStatusCode());
        }

        @Test
        @DisplayName("should reject non-4xx for ClientError")
        void shouldRejectNon4xxForClientError() {
            assertThrows(IllegalArgumentException.class,
                    () -> new HttpClientException.ClientError(200, "ok", null));
            assertThrows(IllegalArgumentException.class,
                    () -> new HttpClientException.ClientError(500, "error", null));
        }

        @Test
        @DisplayName("should reject non-5xx for ServerError")
        void shouldRejectNon5xxForServerError() {
            assertThrows(IllegalArgumentException.class,
                    () -> new HttpClientException.ServerError(404, "not found", null));
        }
    }

    @Nested
    @DisplayName("HttpRestClientConfig")
    class HttpRestClientConfigTest {

        @Test
        @DisplayName("should build with defaults")
        void shouldBuildWithDefaults() {
            HttpRestClientConfig config = HttpRestClientConfig.defaults();
            assertNull(config.baseUrl());
            assertTrue(config.followRedirects());
            assertTrue(config.compress());
        }

        @Test
        @DisplayName("should build with all options")
        void shouldBuildWithAllOptions() {
            HttpRestClientConfig config = HttpRestClientConfig.builder()
                    .baseUrl("https://api.example.com")
                    .connectTimeout(java.time.Duration.ofSeconds(5))
                    .readTimeout(java.time.Duration.ofSeconds(30))
                    .defaultHeaders(Map.of("Authorization", "Bearer token"))
                    .followRedirects(false)
                    .compress(false)
                    .defaultApiVersion("2.0")
                    .apiVersionHeader("X-API-Version")
                    .build();

            assertEquals("https://api.example.com", config.baseUrl());
            assertEquals(java.time.Duration.ofSeconds(5), config.connectTimeout());
            assertFalse(config.followRedirects());
            assertEquals("Bearer token", config.defaultHeaders().get("Authorization"));
            assertEquals("2.0", config.defaultApiVersion());
        }

        @Test
        @DisplayName("should add cookies incrementally")
        void shouldAddCookiesIncrementally() {
            HttpRestClientConfig config = HttpRestClientConfig.builder()
                    .defaultCookie("session", "abc123")
                    .defaultCookie("theme", "dark")
                    .build();

            assertEquals("abc123", config.defaultCookies().get("session"));
            assertEquals("dark", config.defaultCookies().get("theme"));
        }

        @Test
        @DisplayName("should force backend type")
        void shouldForceBackendType() {
            HttpRestClientConfig config = HttpRestClientConfig.builder()
                    .forceBackend(HttpRestClient.BackendType.JDK)
                    .build();

            assertEquals(HttpRestClient.BackendType.JDK, config.forcedBackend());
        }
    }
}
