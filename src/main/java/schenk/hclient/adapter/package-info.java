/**
 * Universal REST Client — adapter implementations for backend HTTP engines.
 *
 * <p>This package contains the concrete implementations of
 * {@link schenk.hclient.HttpRestClient} for each supported
 * HTTP backend:</p>
 * <ul>
 *   <li>{@link schenk.hclient.adapter.SpringRestClientAdapter} —
 *       Spring Framework 7.0.8 RestClient backend</li>
 *   <li>{@link schenk.hclient.adapter.JdkHttpRestClientAdapter} —
 *       JDK 25 java.net.http.HttpClient backend</li>
 * </ul>
 *
 * @since 1.0.0
 */
package schenk.hclient.adapter;
