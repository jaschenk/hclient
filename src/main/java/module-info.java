/**
 * Java Platform Module System descriptor for the Universal REST Client library.
 *
 * <p>Requires and exports the core REST client abstraction and adapter packages.
 * Both the Spring RestClient and JDK HttpClient backends are available at runtime
 * based on classpath detection by {@link schenk.hclient.HttpRestClientFactory}.</p>
 */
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
