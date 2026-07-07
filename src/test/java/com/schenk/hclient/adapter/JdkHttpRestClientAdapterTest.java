package schenk.hclient.adapter;

import schenk.hclient.*;
import org.junit.jupiter.api.*;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link JdkHttpRestClientAdapter} using MockWebServer.
 */
@DisplayName("JDK HttpClient Adapter - Integration Tests")
class JdkHttpRestClientAdapterTest {

    private MockWebServer server;
    private HttpRestClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        String baseUrl = server.url("/").toString();

        client = HttpRestClientFactory.create()
                .useJdkBackend()
                .baseUrl(baseUrl)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    @DisplayName("should perform GET request and retrieve String body")
    void shouldGetWithString() throws InterruptedException {
        server.enqueue(new MockResponse()
                .setBody("Hello, World!")
                .setHeader("Content-Type", "text/plain")
                .setResponseCode(200));

        HttpResult<String> result = client.get("/api/hello")
                .retrieve(String.class);

        assertTrue(result.isSuccessful());
        assertEquals(200, result.statusCode());
        assertEquals("Hello, World!", result.body());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/hello", request.getPath());
    }

    @Test
    @DisplayName("should perform GET request and deserialize JSON")
    void shouldGetWithJson() throws InterruptedException {
        server.enqueue(new MockResponse()
                .setBody("{\"name\":\"Alice\",\"email\":\"alice@example.com\"}")
                .setHeader("Content-Type", "application/json")
                .setResponseCode(200));

        HttpResult<TestUser> result = client.get("/api/users/1")
                .accept("application/json")
                .retrieve(TestUser.class);

        assertTrue(result.isSuccessful());
        assertNotNull(result.body());
        assertEquals("Alice", result.body().name());
        assertEquals("alice@example.com", result.body().email());
    }

    @Test
    @DisplayName("should perform POST request with JSON body")
    void shouldPostWithJson() throws InterruptedException {
        server.enqueue(new MockResponse()
                .setBody("{\"id\":1,\"name\":\"Bob\",\"email\":\"bob@example.com\"}")
                .setHeader("Content-Type", "application/json")
                .setResponseCode(201));

        TestUser user = new TestUser("Bob", "bob@example.com");
        HttpResult<TestUser> result = client.post("/api/users")
                .contentType("application/json")
                .body(user)
                .retrieve(TestUser.class);

        assertEquals(201, result.statusCode());
        assertNotNull(result.body());

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertTrue(request.getBody().readUtf8().contains("Bob"));
    }

    @Test
    @DisplayName("should perform PUT request")
    void shouldPutRequest() throws InterruptedException {
        server.enqueue(new MockResponse().setResponseCode(204));

        HttpResult<Void> result = client.put("/api/users/1")
                .contentType("application/json")
                .body(new TestUser("Updated", "updated@example.com"))
                .retrieveBodiless();

        assertEquals(204, result.statusCode());

        RecordedRequest request = server.takeRequest();
        assertEquals("PUT", request.getMethod());
    }

    @Test
    @DisplayName("should perform DELETE request")
    void shouldDeleteRequest() throws InterruptedException {
        server.enqueue(new MockResponse().setResponseCode(204));

        HttpResult<Void> result = client.delete("/api/users/1")
                .retrieveBodiless();

        assertEquals(204, result.statusCode());

        RecordedRequest request = server.takeRequest();
        assertEquals("DELETE", request.getMethod());
    }

    @Test
    @DisplayName("should perform PATCH request")
    void shouldPatchRequest() throws InterruptedException {
        server.enqueue(new MockResponse()
                .setBody("{\"name\":\"Patched\"}")
                .setHeader("Content-Type", "application/json")
                .setResponseCode(200));

        HttpResult<TestUser> result = client.patch("/api/users/1")
                .contentType("application/json")
                .body(new TestUser("Patched", "patched@example.com"))
                .retrieve(TestUser.class);

        assertEquals(200, result.statusCode());

        RecordedRequest request = server.takeRequest();
        assertEquals("PATCH", request.getMethod());
    }

    @Test
    @DisplayName("should send custom headers")
    void shouldSendCustomHeaders() throws InterruptedException {
        server.enqueue(new MockResponse().setBody("OK").setResponseCode(200));

        client.get("/api/secure")
                .header("Authorization", "Bearer my-token")
                .header("X-Request-Id", "12345")
                .retrieve(String.class);

        RecordedRequest request = server.takeRequest();
        assertEquals("Bearer my-token", request.getHeader("Authorization"));
        assertEquals("12345", request.getHeader("X-Request-Id"));
    }

    @Test
    @DisplayName("should handle 404 client error")
    void shouldHandleClientError() {
        server.enqueue(new MockResponse()
                .setBody("Not Found")
                .setResponseCode(404));

        HttpClientException ex = assertThrows(HttpClientException.class, () ->
                client.get("/api/missing")
                        .retrieve(String.class));

        assertTrue(ex instanceof HttpClientException.ClientError);
        assertEquals(404, ex.getStatusCode());
    }

    @Test
    @DisplayName("should handle 500 server error")
    void shouldHandleServerError() {
        server.enqueue(new MockResponse()
                .setBody("Internal Server Error")
                .setResponseCode(500));

        HttpClientException ex = assertThrows(HttpClientException.class, () ->
                client.get("/api/broken")
                        .retrieve(String.class));

        assertTrue(ex instanceof HttpClientException.ServerError);
        assertEquals(500, ex.getStatusCode());
    }

    @Test
    @DisplayName("should use custom error handler")
    void shouldUseCustomErrorHandler() {
        server.enqueue(new MockResponse().setBody("Rate Limited").setResponseCode(429));

        HttpClientException[] caught = {null};
        try {
            client.get("/api/rate-limited")
                    .errorHandler((result, body) -> {
                        caught[0] = HttpClientException.create(
                                result.statusCode(), "Custom: Rate limited", body);
                        throw caught[0];
                    })
                    .retrieve(String.class);
        } catch (HttpClientException e) {
            // Expected
        }

        assertNotNull(caught[0]);
        assertEquals(429, caught[0].getStatusCode());
    }

    @Test
    @DisplayName("should use exchange method for full control")
    void shouldUseExchangeMethod() throws InterruptedException {
        server.enqueue(new MockResponse()
                .setBody("Exchange Result")
                .setHeader("X-Custom", "value")
                .setResponseCode(200));

        HttpResult<String> result = client.exchange(builder -> builder
                .method(HttpMethod.GET)
                .uri("/api/exchange")
                .header("X-Test", "exchange")
                .build(), String.class);

        assertTrue(result.isSuccessful());
        assertEquals("Exchange Result", result.body());
        assertEquals("value", result.headerValue("X-Custom"));

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("exchange", request.getHeader("X-Test"));
    }

    @Test
    @DisplayName("should report correct backend type")
    void shouldReportCorrectBackendType() {
        assertEquals(HttpRestClient.BackendType.JDK, client.getBackendType());
    }

    @Test
    @DisplayName("should set request timeout on the request spec")
    void shouldSetRequestTimeout() {
        // Verify that timeout configuration is accepted without error
        // Actual timeout enforcement is handled by the JDK HttpClient internally
        assertDoesNotThrow(() -> {
            HttpRestClient timeoutClient = HttpRestClientFactory.create()
                    .useJdkBackend()
                    .baseUrl(server.url("/").toString())
                    .build();

            server.enqueue(new MockResponse()
                    .setBody("Fast")
                    .setResponseCode(200));

            HttpResult<String> result = timeoutClient.get("/api/fast")
                    .timeout(Duration.ofMillis(5000))
                    .retrieve(String.class);

            assertTrue(result.isSuccessful());
            assertEquals("Fast", result.body());
        });
    }

    /**
     * Test record for JSON serialization/deserialization.
     */
    record TestUser(String name, String email) {}
}
