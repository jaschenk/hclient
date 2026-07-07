/**
 * Universal REST Client — A Java library abstracting Spring RestClient and JDK HttpClient.
 *
 * <p>This library provides a unified, fluent API for making HTTP REST calls
 * that works with either Spring Framework's {@code RestClient} (7.0.8+) or
 * the native JDK {@code java.net.http.HttpClient} (JDK 25). The backend
 * selection can be automatic (based on classpath detection) or explicit.</p>
 *
 * <h2>Quick Start</h2>
 * <pre>{@code
 * import com.ninjatech.restclient.*;
 *
 * // Auto-detect backend
 * HttpRestClient client = HttpRestClientFactory.create().build();
 *
 * // Make a GET request
 * HttpResult<String> result = client.get("https://api.example.com/data")
 *     .accept("application/json")
 *     .retrieve(String.class);
 *
 * if (result.isSuccessful()) {
 *     System.out.println(result.body());
 * }
 * }</pre>
 *
 * <h2>Key Types</h2>
 * <ul>
 *   <li>{@link schenk.hclient.HttpRestClient} — The main client interface</li>
 *   <li>{@link schenk.hclient.HttpRestClientFactory} — Factory for creating clients</li>
 *   <li>{@link schenk.hclient.HttpResult} — Immutable response record</li>
 *   <li>{@link schenk.hclient.HttpRestClientConfig} — Configuration record</li>
 *   <li>{@link schenk.hclient.HttpClientException} — Exception hierarchy</li>
 * </ul>
 *
 * @since 1.0.0
 */
package cschenk.hclient;
