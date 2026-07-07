# Universal REST Client

A modern Java REST client library that abstracts over either **Spring Framework 7's RestClient** or the **native JDK 25 HttpClient**, providing a unified fluent API that works seamlessly with either backend. Built on JDK 25 with Spring Framework 7.0.8, Jackson 3.2.0, and JSpecify 1.0.0 for null-safety.

---

## Overview

The Universal REST Client library solves a common architectural problem: applications that want to use a clean, consistent HTTP client API without being tightly coupled to a specific HTTP implementation. Whether you are building a Spring Boot application that should leverage Spring's rich `RestClient` ecosystem, or a lightweight microservice that prefers the zero-dependency JDK `HttpClient`, this library gives you a single API that adapts to either backend automatically.

The library uses the **Strategy Pattern** with two adapter implementations — `SpringRestClientAdapter` and `JdkHttpRestClientAdapter` — behind a common `HttpRestClient` interface. A **Factory Pattern** with auto-detection (`HttpRestClientFactory`) checks the classpath for Spring's `RestClient` and falls back to the JDK `HttpClient` if Spring is unavailable, so you never need to think about which backend is available at runtime.

### Why This Library?

- **Unified API**: Write your HTTP interaction code once against `HttpRestClient` and it works with either Spring or JDK backend without modification.
- **Auto-Detection**: The factory automatically detects which backend is available on the classpath, preferring Spring when present and falling back to JDK.
- **Explicit Control**: When you need to force a specific backend, the fluent builder makes it trivial with `useSpringBackend()` or `useJdkBackend()`.
- **Modern Stack**: Targets JDK 25 (latest LTS), Spring Framework 7.0.8, Jackson 3.2.0, and JSpecify 1.0.0 null-safety annotations.
- **Fluent API**: A clean, chainable request building experience inspired by Spring's `RestClient` but backend-agnostic.
- **Type-Safe Responses**: Immutable `HttpResult<T>` records with status code, headers, and typed body, plus convenience methods like `isSuccessful()`, `headerValue()`, and `httpStatus()`.

---

## Requirements

| Requirement | Version |
|---|---|
| Java Development Kit | 25 (LTS) |
| Spring Framework | 7.0.8 |
| Jackson | 3.2.0 |
| JSpecify | 1.0.0 |
| Maven | 3.9+ |

> **Note:** JDK 25 enables preview features (`--enable-preview`) used for compact constructor patterns in records and enhanced switch expressions.

---

## Maven Dependency

```xml
<dependency>
    <groupId>schenk</groupId>
    <artifactId>schenk.hclient</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Repository Configuration

If not yet available on Maven Central, install locally:

```bash
git clone <repository-url>
cd universal-rest-client
mvn clean install
```

---

## Quick Start

### 1. Auto-Detect Backend (Recommended)

The simplest way to create a client — the factory detects which backend is available on the classpath:

```java
import schenk.hclient.HttpRestClient;
import schenk.hclient.HttpRestClientFactory;
import schenk.hclient.HttpResult;

HttpRestClient client = HttpRestClientFactory.createDefault();

HttpResult<String> result = client.get("https://api.example.com/users")
    .header("Accept", "application/json")
    .retrieve(String.class);

System.out.println("Status: " + result.statusCode());
System.out.println("Body: " + result.body());
```

### 2. Explicitly Choose Spring Backend

```java
HttpRestClient client = HttpRestClientFactory.create()
    .useSpringBackend()
    .baseUrl("https://api.example.com")
    .connectTimeout(Duration.ofSeconds(10))
    .defaultHeader("Authorization", "Bearer my-token")
    .build();

HttpResult<User> result = client.get("/users/42")
    .accept("application/json")
    .retrieve(User.class);
```

### 3. Explicitly Choose JDK Backend

```java
HttpRestClient client = HttpRestClientFactory.create()
    .useJdkBackend()
    .baseUrl("https://api.example.com")
    .connectTimeout(Duration.ofSeconds(10))
    .followRedirects(true)
    .build();

HttpResult<User> result = client.get("/users/42")
    .accept("application/json")
    .retrieve(User.class);
```

---

## Architecture

### Design Patterns

The library employs two well-established design patterns to achieve its flexibility and extensibility:

**Strategy Pattern** — The `HttpRestClient` interface defines the unified contract for all HTTP operations. Two concrete adapters implement this interface using different backends:

- `SpringRestClientAdapter` — Delegates to Spring Framework 7's `RestClient`, leveraging its message converter ecosystem, interceptors, API versioning, and content negotiation.
- `JdkHttpRestClientAdapter` — Delegates to JDK 25's `java.net.http.HttpClient`, providing a zero-dependency HTTP client with HTTP/2 support, virtual thread compatibility, and JSON serialization via Jackson 3.x.

**Factory Pattern** — `HttpRestClientFactory` encapsulates the creation logic with auto-detection. It checks whether `org.springframework.web.client.RestClient` is loadable on the classpath. If found, it creates a `SpringRestClientAdapter`; otherwise, it falls back to a `JdkHttpRestClientAdapter`. The factory also provides a fluent builder API for explicit backend selection and client configuration.

### Package Structure

```
schenk.hclient
├── HttpRestClient              — Core abstraction interface (with inner types)
│   ├── BackendType             — SPRING or JDK enum
│   ├── RequestSpec             — Fluent request builder (method-specific)
│   ├── RequestBuilder          — Full request builder (for exchange())
│   ├── BuiltRequest            — Immutable built request snapshot
│   └── ErrorHandler            — Custom error handler callback
├── HttpResult<T>               — Immutable response record
├── HttpMethod                  — HTTP methods enum
├── HttpStatusCode              — Common HTTP status codes enum
├── HttpClientException         — Exception hierarchy
│   ├── ClientError             — 4xx errors
│   ├── ServerError             — 5xx errors
│   ├── ConnectionError         — I/O and timeout errors
│   └── SerializationError      — JSON parse/serialize errors
├── HttpRestClientConfig        — Immutable configuration record
├── HttpRestClientFactory       — Factory with builder and auto-detection
└── adapter
    ├── SpringRestClientAdapter — Spring RestClient backend
    └── JdkHttpRestClientAdapter— JDK HttpClient backend
```

### Module Descriptor

The library is a proper Java Module (JPMS) with the module name `schenk.hclient`:

```java
module schenk.hclient {
    requires transitive java.net.http;
    requires transitive org.jspecify;
    requires spring.web;
    requires spring.context;
    requires tools.jackson.databind;
    requires tools.jackson.core;
    exports schenk.hclient;
    exports schenk.hclient.adapter;
}
```

The `java.net.http` and `org.jspecify` modules are required transitively so consumers automatically have access to `HttpClient` types and `@Nullable` annotations.

---

## Core API Reference

### HttpRestClient Interface

The central abstraction that all HTTP operations flow through:

#### HTTP Method Entry Points

Each HTTP method has two variants — one accepting a URI string (which may contain template variables), and one accepting a `java.net.URI`:

```java
RequestSpec get(String uri);
RequestSpec get(URI uri);
RequestSpec post(String uri);
RequestSpec post(URI uri);
RequestSpec put(String uri);
RequestSpec put(URI uri);
RequestSpec patch(String uri);
RequestSpec patch(URI uri);
RequestSpec delete(String uri);
RequestSpec delete(URI uri);
RequestSpec head(String uri);
RequestSpec head(URI uri);
RequestSpec options(String uri);
RequestSpec options(URI uri);
RequestSpec method(HttpMethod method, String uri);
RequestSpec method(HttpMethod method, URI uri);
```

#### Exchange Methods

For maximum control over request construction:

```java
<T> HttpResult<T> exchange(Consumer<RequestBuilder> requestConsumer, Class<T> responseType);
HttpResult<InputStream> exchangeForStream(Consumer<RequestBuilder> requestConsumer);
```

#### Backend Detection

```java
BackendType getBackendType();  // Returns SPRING or JDK
```

### RequestSpec — Fluent Request Builder

The `RequestSpec` interface provides a fluent, chainable API for configuring and executing requests:

```java
// Header configuration
RequestSpec header(String name, String value);
RequestSpec headers(Consumer<Map<String, List<String>>> headersConsumer);
RequestSpec accept(String... mediaTypes);
RequestSpec contentType(String mediaType);
RequestSpec contentLength(long contentLength);
RequestSpec cookie(String name, String value);

// Body configuration
RequestSpec body(Object body);       // Auto-serialized (JSON for JDK backend)
RequestSpec body(String body);       // Raw string body
RequestSpec body(InputStream stream); // Stream body

// Request options
RequestSpec timeout(Duration timeout);
RequestSpec uriVariable(String name, Object value);
RequestSpec uriVariables(Map<String, Object> variables);
RequestSpec errorHandler(ErrorHandler errorHandler);

// Terminal operations
<T> HttpResult<T> retrieve(Class<T> responseType);
HttpResult<Void> retrieveBodiless();
<T> HttpResult<T> toEntity(Class<T> responseType);
```

### HttpResult — Immutable Response Record

The response is captured as an immutable record with rich convenience methods:

```java
record HttpResult<T>(int statusCode, Map<String, List<String>> headers, @Nullable T body)
```

**Status Classification Methods:**

```java
boolean isSuccessful();      // 2xx
boolean isError();           // 4xx or 5xx
boolean isClientError();     // 4xx
boolean isServerError();     // 5xx
```

**Header Access Methods:**

```java
@Nullable String headerValue(String name);          // Case-insensitive, first value
List<String> headerValues(String name);              // Case-insensitive, all values
@Nullable HttpStatusCode httpStatus();               // Resolved enum (or null for unknown codes)
```

**Transformation Methods:**

```java
<U> HttpResult<U> map(Function<T, U> mapper);        // Transform the body
HttpResult<Void> toBodiless();                        // Discard the body
```

**Factory Methods:**

```java
static <T> HttpResult<T> ok(T body, Map<String, List<String>> headers);
static <T> HttpResult<T> error(int statusCode, Map<String, List<String>> headers);
```

### HttpClientException Hierarchy

The library provides a structured exception hierarchy that maps HTTP error conditions to specific exception types:

```
HttpClientException (base)
├── ClientError        — 4xx status codes (e.g., 404 Not Found)
├── ServerError        — 5xx status codes (e.g., 500 Internal Server Error)
├── ConnectionError    — I/O failures, timeouts, and connection refused
└── SerializationError — JSON parse/serialize failures
```

All exception types carry meaningful information:

```java
// ClientError and ServerError provide the status code and response body
@Nullable Integer getStatusCode();
@Nullable String getResponseBody();
boolean hasStatusCode();

// ConnectionError and SerializationError wrap the original cause
HttpClientException(String message, Throwable cause)
```

The static factory method `HttpClientException.create(int statusCode, String message, String body)` automatically selects the correct subtype:

```java
// Returns ClientError for 4xx
HttpClientException.create(404, "Not Found", "Resource not found");

// Returns ServerError for 5xx
HttpClientException.create(500, "Server Error", null);

// Returns base HttpClientException for other codes
HttpClientException.create(302, "Redirect", null);
```

---

## Configuration

### HttpRestClientConfig

All client configuration is captured in the immutable `HttpRestClientConfig` record:

```java
record HttpRestClientConfig(
    @Nullable String baseUrl,
    @Nullable Duration connectTimeout,
    @Nullable Duration readTimeout,
    Map<String, String> defaultHeaders,
    Map<String, String> defaultCookies,
    Map<String, Object> defaultUriVariables,
    boolean followRedirects,
    boolean compress,
    @Nullable Object defaultApiVersion,
    @Nullable String apiVersionHeader,
    @Nullable Object objectMapper,
    HttpRestClient.@Nullable BackendType forcedBackend
)
```

### Builder API

Configuration is constructed via a fluent builder:

```java
HttpRestClientConfig config = HttpRestClientConfig.builder()
    .baseUrl("https://api.example.com")
    .connectTimeout(Duration.ofSeconds(5))
    .readTimeout(Duration.ofSeconds(30))
    .defaultHeader("Authorization", "Bearer token")
    .defaultHeader("X-Request-Id", "uuid-1234")
    .defaultCookie("session", "abc123")
    .defaultCookie("theme", "dark")
    .defaultUriVariable("version", "v2")
    .followRedirects(true)
    .compress(true)
    .defaultApiVersion("2.0")
    .apiVersionHeader("X-API-Version")
    .forceBackend(HttpRestClient.BackendType.SPRING)
    .build();
```

### Factory Builder

The `HttpRestClientFactory` provides its own builder that mirrors the config options:

```java
HttpRestClient client = HttpRestClientFactory.create()
    .useSpringBackend()                     // or .useJdkBackend()
    .baseUrl("https://api.example.com")
    .connectTimeout(Duration.ofSeconds(5))
    .readTimeout(Duration.ofSeconds(30))
    .defaultHeader("Authorization", "Bearer token")
    .defaultCookie("session", "abc123")
    .followRedirects(true)
    .compress(true)
    .defaultApiVersion("2.0")
    .apiVersionHeader("X-API-Version")
    .build();
```

### Auto-Detection Logic

When no explicit backend is selected, the factory follows this logic:

1. If `forcedBackend` is set in the config, use that backend type.
2. If Spring's `RestClient` class is loadable from the classpath, use `SPRING`.
3. Otherwise, fall back to `JDK` (which is always available in JDK 25).

```java
// Inspect what backend was auto-detected
HttpRestClient client = HttpRestClientFactory.createDefault();
System.out.println("Using backend: " + client.getBackendType());

// Or check availability directly
boolean springAvailable = HttpRestClientFactory.isSpringRestClientAvailable();
boolean jdkAvailable = HttpRestClientFactory.isJdkHttpClientAvailable();
```

---

## Usage Examples

### Basic GET Request

```java
HttpRestClient client = HttpRestClientFactory.createDefault();

HttpResult<String> result = client.get("https://httpbin.org/get")
    .header("X-Custom-Header", "my-value")
    .accept("application/json")
    .retrieve(String.class);

if (result.isSuccessful()) {
    System.out.println("Response: " + result.body());
}
```

### POST with JSON Body

```java
record CreateUserRequest(String name, String email) {}
record CreateUserResponse(long id, String name, String email) {}

HttpRestClient client = HttpRestClientFactory.create()
    .useSpringBackend()
    .baseUrl("https://api.example.com")
    .build();

CreateUserRequest request = new CreateUserRequest("Alice", "alice@example.com");
HttpResult<CreateUserResponse> result = client.post("/users")
    .contentType("application/json")
    .body(request)
    .retrieve(CreateUserResponse.class);

System.out.println("Created user with ID: " + result.body().id());
```

### PUT with Bodiless Response

```java
HttpResult<Void> result = client.put("/users/42")
    .contentType("application/json")
    .body(updatedUser)
    .retrieveBodiless();

System.out.println("Update status: " + result.statusCode());
```

### DELETE

```java
HttpResult<Void> result = client.delete("/users/42")
    .retrieveBodiless();
```

### Custom Error Handling

```java
HttpResult<String> result = client.get("/api/maybe-error")
    .errorHandler((httpResult, body) -> {
        if (httpResult.statusCode() == 404) {
            throw new ResourceNotFoundException("Resource not found: " + body);
        }
        if (httpResult.statusCode() == 429) {
            throw new RateLimitExceededException("Rate limited: " + body);
        }
        throw HttpClientException.create(httpResult.statusCode(), "HTTP error", body);
    })
    .retrieve(String.class);
```

### Full Exchange with RequestBuilder

The `exchange` method provides maximum flexibility when the HTTP method and URI need to be determined dynamically:

```java
HttpResult<String> result = client.exchange(builder -> builder
    .method(HttpMethod.POST)
    .uri(URI.create("https://api.example.com/users"))
    .header("Authorization", "Bearer my-token")
    .contentType("application/json")
    .body(new CreateUserRequest("Bob", "bob@example.com"))
    .build(), String.class);
```

### Streaming Response

For large responses, use `exchangeForStream` to get the response as an `InputStream`:

```java
HttpResult<InputStream> result = client.exchangeForStream(builder -> builder
    .method(HttpMethod.GET)
    .uri("https://api.example.com/large-export")
    .header("Accept", "application/octet-stream")
    .build());

try (InputStream stream = result.body()) {
    // Process the stream incrementally
    byte[] buffer = new byte[8192];
    int bytesRead;
    while ((bytesRead = stream.read(buffer)) != -1) {
        // Handle chunk
    }
}
```

### Custom Configuration with Spring Backend

```java
HttpRestClient client = HttpRestClientFactory.create()
    .useSpringBackend()
    .baseUrl("https://api.example.com")
    .connectTimeout(Duration.ofSeconds(5))
    .readTimeout(Duration.ofSeconds(30))
    .defaultHeader("Authorization", "Bearer my-token")
    .defaultHeader("X-Api-Key", "key-123")
    .defaultCookie("session", "abc123")
    .defaultApiVersion("2.0")
    .apiVersionHeader("X-API-Version")
    .followRedirects(true)
    .build();
```

### Accessing the Underlying Delegate

For advanced operations that go beyond the unified API, you can access the underlying backend client directly:

```java
HttpRestClient client = HttpRestClientFactory.createDefault();

if (client instanceof SpringRestClientAdapter springAdapter) {
    RestClient restClient = springAdapter.getDelegate();
    // Use Spring-specific features not covered by the unified API
}

if (client instanceof JdkHttpRestClientAdapter jdkAdapter) {
    HttpClient httpClient = jdkAdapter.getDelegate();
    // Use JDK-specific features like WebSocket, HTTP/2 multiplexing, etc.
}
```

---

## Backend Comparison

| Feature | Spring RestClient | JDK HttpClient |
|---|---|---|
| **HTTP/2** | Via server configuration | Enabled by default |
| **JSON Serialization** | Spring message converters (Jackson 3.x) | Direct Jackson 3.x ObjectMapper |
| **Content Negotiation** | Full Spring MediaType system | Manual Accept/Content-Type headers |
| **Message Converters** | Pluggable converter chain | JSON only (via Jackson) |
| **Interceptors** | Supported via request factory | Not supported |
| **API Versioning** | `defaultApiVersion` / `apiVersionInserter` | Manual header setting |
| **Multipart** | Supported via message converters | Manual construction |
| **Virtual Threads** | Compatible | Compatible |
| **External Dependencies** | Spring Web + Spring Context | None (beyond Jackson) |
| **Module Name** | `spring.web` (automatic) | `java.net.http` |

### When to Use Spring Backend

- Running inside a Spring Boot / Spring Framework application
- Need Spring's message converter ecosystem (XML, Protobuf, etc.)
- Require interceptors or request initializers
- Want API versioning inserter support
- Already have Spring on the classpath

### When to Use JDK Backend

- Building a lightweight application with minimal dependencies
- Running outside of a Spring container
- Need HTTP/2 multiplexing or WebSocket upgrade
- Want the smallest possible dependency footprint
- Prefer explicit control over serialization

---

## Error Handling Strategy

The library provides a layered error handling approach:

### 1. Automatic Status Code Classification

When a response has a 4xx or 5xx status code, the library automatically throws the appropriate exception subtype:

```java
try {
    HttpResult<String> result = client.get("/api/users/999").retrieve(String.class);
} catch (HttpClientException.ClientError e) {
    // 4xx: e.getStatusCode() == 404
    // e.getResponseBody() contains the error body
} catch (HttpClientException.ServerError e) {
    // 5xx: e.getStatusCode() == 500
} catch (HttpClientException.ConnectionError e) {
    // I/O failure, timeout, connection refused
} catch (HttpClientException.SerializationError e) {
    // JSON parse/serialize failure
}
```

### 2. Custom Error Handlers

Override the default error handling on a per-request basis:

```java
HttpResult<String> result = client.get("/api/data")
    .errorHandler((httpResult, body) -> {
        // Custom logic: maybe throw a domain-specific exception
        // or log and swallow to let the caller handle null body
        if (httpResult.statusCode() == 503) {
            throw new ServiceUnavailableException("Service temporarily unavailable");
        }
        throw HttpClientException.create(httpResult.statusCode(), "Error", body);
    })
    .retrieve(String.class);
```

### 3. Inspecting HttpResult

Even successful responses can be inspected for edge cases:

```java
HttpResult<String> result = client.get("/api/data").retrieve(String.class);

if (result.isSuccessful()) {
    String body = result.body();
    String contentType = result.headerValue("Content-Type");
    HttpStatusCode status = result.httpStatus();  // Enum if known, null otherwise
} else if (result.isClientError()) {
    // Shouldn't reach here normally (exception thrown), but useful for
    // custom error handler scenarios
}
```

---

## Null Safety

The library uses **JSpecify 1.0.0** annotations for null-safety, following the same standard adopted by Spring Framework 7. JSpecify provides `TYPE_USE` annotations, meaning `@Nullable` annotates the type (not the variable), which is important for correct usage with generic type parameters and nested types:

```java
// Correct JSpecify usage for TYPE_USE annotations
HttpRestClient.@Nullable BackendType forcedBackend   // Nullable nested type
@Nullable String baseUrl                               // Nullable top-level type
@Nullable T body                                       // Nullable type parameter
```

All public API methods document their nullability contracts through these annotations. When consuming the library, IDEs that support JSpecify (IntelliJ IDEA, Eclipse) will provide null-check warnings.

---

## Java Module System (JPMS)

The library is a proper Java Module with a `module-info.java` descriptor:

```java
module schenk.hclient {
    requires transitive java.net.http;
    requires transitive org.jspecify;
    requires spring.web;
    requires spring.context;
    requires tools.jackson.databind;
    requires tools.jackson.core;
    exports schenk.hclient;
    exports schenk.hclient.adapter;
}
```

**Key design decisions:**

- `java.net.http` and `org.jspecify` are `requires transitive` so consumers can use `HttpClient` and `@Nullable` without declaring their own `requires` directives.
- Spring modules (`spring.web`, `spring.context`) are optional at runtime — the JDK adapter works without them.
- Both `schenk.hclient` and `schenk.hclient.adapter` are exported, allowing consumers to access the delegate clients for advanced operations.

---

## Testing

The project includes 50 unit and integration tests:

- **ModelTest** — 27 tests covering `HttpResult`, `HttpMethod`, `HttpStatusCode`, `HttpClientException`, and `HttpRestClientConfig`
- **HttpRestClientFactoryTest** — 10 tests covering backend detection, builder configuration, and request API
- **JdkHttpRestClientAdapterTest** — 13 integration tests using OkHttp MockWebServer for real HTTP interactions

### Running Tests

```bash
mvn test
```

### Test Results

```
Tests run: 50, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## Building from Source

### Prerequisites

- JDK 25 (Eclipse Temurin or Oracle JDK)
- Maven 3.9+

### Build Commands

```bash
# Full build with tests
mvn clean verify

# Compile only (skip tests)
mvn clean compile

# Run tests only
mvn test

# Generate JAR
mvn clean package

# Install to local Maven repository
mvn clean install
```

### Preview Features

The project uses JDK 25 preview features (`--enable-preview`) which are automatically configured in the Maven Compiler Plugin and Surefire Plugin.

---

## Project Structure

```
universal-rest-client/
├── pom.xml
├── README.md
├── src/
│   ├── main/
│   │   └── java/
│   │       ├── module-info.java
│   │       └── schenk/hclient/
│   │           ├── package-info.java
│   │           ├── HttpRestClient.java
│   │           ├── HttpResult.java
│   │           ├── HttpMethod.java
│   │           ├── HttpStatusCode.java
│   │           ├── HttpClientException.java
│   │           ├── HttpRestClientConfig.java
│   │           ├── HttpRestClientFactory.java
│   │           └── adapter/
│   │               ├── package-info.java
│   │               ├── SpringRestClientAdapter.java
│   │               └── JdkHttpRestClientAdapter.java
│   └── test/
│       └── java/
│           └── schenk/hclient/
│               ├── ModelTest.java
│               ├── HttpRestClientFactoryTest.java
│               └── adapter/
│                   └── JdkHttpRestClientAdapterTest.java
```

---

## License

This project is provided as-is for educational and professional use. See the repository for license details.

---

## Changelog

### 1.0.0

- Initial release targeting JDK 25 and Spring Framework 7.0.8
- Unified `HttpRestClient` interface with Spring RestClient and JDK HttpClient backends
- Auto-detection factory with explicit backend selection
- Fluent request builder API with `RequestSpec` and `RequestBuilder`
- Immutable `HttpResult<T>` record with status classification and header access
- `HttpClientException` hierarchy: `ClientError`, `ServerError`, `ConnectionError`, `SerializationError`
- Full JPMS module descriptor
- JSpecify 1.0.0 null-safety annotations
- Jackson 3.2.0 for JSON serialization
- 50 unit and integration tests
