package schenk.hclient;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the {@link HttpRestClientFactory} — backend detection,
 * builder configuration, and client creation.
 */
@DisplayName("HttpRestClientFactory")
class HttpRestClientFactoryTest {

    @Nested
    @DisplayName("Backend Detection")
    class BackendDetectionTest {

        @Test
        @DisplayName("should detect JDK HttpClient availability")
        void shouldDetectJdkHttpClient() {
            // JDK HttpClient is always available in JDK 25
            assertTrue(HttpRestClientFactory.isJdkHttpClientAvailable());
        }

        @Test
        @DisplayName("should detect a backend (at minimum JDK)")
        void shouldDetectAtLeastJdk() {
            HttpRestClient.BackendType backend = HttpRestClientFactory.detectBackend();
            assertNotNull(backend);
            // In this test environment, Spring should be on the classpath
            assertTrue(backend == HttpRestClient.BackendType.SPRING
                    || backend == HttpRestClient.BackendType.JDK);
        }

        @Test
        @DisplayName("should auto-detect and create a client")
        void shouldAutoDetectAndCreate() {
            HttpRestClient client = HttpRestClientFactory.createDefault();
            assertNotNull(client);
            assertNotNull(client.getBackendType());
        }
    }

    @Nested
    @DisplayName("Builder Configuration")
    class BuilderConfigurationTest {

        @Test
        @DisplayName("should build JDK backend client")
        void shouldBuildJdkBackendClient() {
            HttpRestClient client = HttpRestClientFactory.create()
                    .useJdkBackend()
                    .baseUrl("https://api.example.com")
                    .connectTimeout(java.time.Duration.ofSeconds(10))
                    .build();

            assertEquals(HttpRestClient.BackendType.JDK, client.getBackendType());
        }

        @Test
        @DisplayName("should build Spring backend client")
        void shouldBuildSpringBackendClient() {
            HttpRestClient client = HttpRestClientFactory.create()
                    .useSpringBackend()
                    .baseUrl("https://api.example.com")
                    .build();

            assertEquals(HttpRestClient.BackendType.SPRING, client.getBackendType());
        }

        @Test
        @DisplayName("should create client from config")
        void shouldCreateFromConfig() {
            HttpRestClientConfig config = HttpRestClientConfig.builder()
                    .baseUrl("https://api.example.com")
                    .connectTimeout(java.time.Duration.ofSeconds(5))
                    .forceBackend(HttpRestClient.BackendType.JDK)
                    .build();

            HttpRestClient client = HttpRestClientFactory.create(config);
            assertEquals(HttpRestClient.BackendType.JDK, client.getBackendType());
        }

        @Test
        @DisplayName("should build with default headers")
        void shouldBuildWithDefaultHeaders() {
            HttpRestClient client = HttpRestClientFactory.create()
                    .useJdkBackend()
                    .defaultHeader("Authorization", "Bearer token")
                    .defaultHeader("X-Request-Id", "test-123")
                    .build();

            assertNotNull(client);
            assertEquals(HttpRestClient.BackendType.JDK, client.getBackendType());
        }

        @Test
        @DisplayName("should build with all options")
        void shouldBuildWithAllOptions() {
            HttpRestClient client = HttpRestClientFactory.create()
                    .useJdkBackend()
                    .baseUrl("https://api.example.com")
                    .connectTimeout(java.time.Duration.ofSeconds(5))
                    .readTimeout(java.time.Duration.ofSeconds(30))
                    .followRedirects(true)
                    .compress(true)
                    .defaultApiVersion("2.0")
                    .apiVersionHeader("X-API-Version")
                    .build();

            assertNotNull(client);
            assertEquals(HttpRestClient.BackendType.JDK, client.getBackendType());
        }
    }

    @Nested
    @DisplayName("Request API")
    class RequestApiTest {

        @Test
        @DisplayName("should create request specs for all HTTP methods")
        void shouldCreateRequestSpecsForAllMethods() {
            HttpRestClient client = HttpRestClientFactory.create()
                    .useJdkBackend()
                    .build();

            // Verify all method entry points return non-null specs
            assertNotNull(client.get("https://example.com"));
            assertNotNull(client.post("https://example.com"));
            assertNotNull(client.put("https://example.com"));
            assertNotNull(client.patch("https://example.com"));
            assertNotNull(client.delete("https://example.com"));
            assertNotNull(client.head("https://example.com"));
            assertNotNull(client.options("https://example.com"));
            assertNotNull(client.method(HttpMethod.GET, "https://example.com"));
        }

        @Test
        @DisplayName("should create request specs with URI objects")
        void shouldCreateRequestSpecsWithUriObjects() {
            HttpRestClient client = HttpRestClientFactory.create()
                    .useJdkBackend()
                    .build();

            java.net.URI uri = java.net.URI.create("https://example.com/api");
            assertNotNull(client.get(uri));
            assertNotNull(client.post(uri));
            assertNotNull(client.put(uri));
            assertNotNull(client.delete(uri));
        }
    }
}
