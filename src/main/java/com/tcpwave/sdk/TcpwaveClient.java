package com.tcpwave.sdk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import java.io.FileInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyStore;
import java.time.Duration;
import java.util.Map;

/**
 * TCPWave REST client — one entry point for the platform's 2,200+ documented
 * REST operations under {@code /tims/rest}.
 *
 * <p>Authentication is either a session token (sent as the
 * {@code TIMS_SESSION_TOKEN} header by default) or a mutual-TLS client
 * certificate (PKCS#12 keystore) — the same model TCPWave's vRA and
 * ServiceNow integrations use.</p>
 *
 * <pre>{@code
 * TcpwaveClient tw = TcpwaveClient.withToken("https://ipam.example.com", token);
 * JsonNode nets = tw.get("hierarchy/network/list", Map.of("organization_name", "Acme"));
 * tw.put("v2/subnet", Map.of("address","10.40.8.0","mask",24,"organization_name","Acme"));
 * }</pre>
 */
public final class TcpwaveClient {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final HttpClient http;
    private final String baseUrl;
    private final String tokenHeader;
    private final String token;

    private TcpwaveClient(HttpClient http, String baseUrl, String tokenHeader, String token) {
        this.http = http;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.tokenHeader = tokenHeader;
        this.token = token;
    }

    /** Session-token authentication (header defaults to TIMS_SESSION_TOKEN). */
    public static TcpwaveClient withToken(String baseUrl, String token) {
        return new TcpwaveClient(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15)).build(),
                baseUrl, "TIMS_SESSION_TOKEN", token);
    }

    /** Session-token auth with a custom header name. */
    public static TcpwaveClient withToken(String baseUrl, String headerName, String token) {
        return new TcpwaveClient(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15)).build(),
                baseUrl, headerName, token);
    }

    /** Mutual-TLS client-certificate authentication from a PKCS#12 keystore. */
    public static TcpwaveClient withClientCert(String baseUrl, String p12Path, char[] password) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (FileInputStream in = new FileInputStream(p12Path)) {
            ks.load(in, password);
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, password);
        SSLContext ssl = SSLContext.getInstance("TLS");
        ssl.init(kmf.getKeyManagers(), null, null);
        return new TcpwaveClient(HttpClient.newBuilder()
                .sslContext(ssl).connectTimeout(Duration.ofSeconds(15)).build(),
                baseUrl, null, null);
    }

    // ---- verbs ------------------------------------------------------------

    public JsonNode get(String path) throws TcpwaveException { return get(path, Map.of()); }

    public JsonNode get(String path, Map<String, ?> query) throws TcpwaveException {
        return send(req(path, query).GET().build());
    }

    public JsonNode post(String path, Object body) throws TcpwaveException {
        return send(req(path, Map.of())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(write(body))).build());
    }

    public JsonNode put(String path, Object body) throws TcpwaveException {
        return send(req(path, Map.of())
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(write(body))).build());
    }

    // ---- plumbing ----------------------------------------------------------

    private HttpRequest.Builder req(String path, Map<String, ?> query) {
        StringBuilder url = new StringBuilder(baseUrl).append("/tims/rest/")
                .append(path.replaceAll("^/+", ""));
        if (!query.isEmpty()) {
            url.append('?');
            query.forEach((k, v) -> url.append(java.net.URLEncoder.encode(k, java.nio.charset.StandardCharsets.UTF_8))
                    .append('=')
                    .append(java.net.URLEncoder.encode(String.valueOf(v), java.nio.charset.StandardCharsets.UTF_8))
                    .append('&'));
            url.setLength(url.length() - 1);
        }
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url.toString()))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json");
        if (token != null) b.header(tokenHeader, token);
        return b;
    }

    private JsonNode send(HttpRequest r) throws TcpwaveException {
        try {
            HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 400) {
                throw new TcpwaveException(resp.statusCode(), resp.body());
            }
            String body = resp.body();
            return (body == null || body.isBlank()) ? JSON.nullNode() : JSON.readTree(body);
        } catch (TcpwaveException e) {
            throw e;
        } catch (Exception e) {
            throw new TcpwaveException(0, "request failed: " + e.getMessage());
        }
    }

    private static String write(Object body) throws TcpwaveException {
        try {
            return body instanceof String s ? s : JSON.writeValueAsString(body);
        } catch (Exception e) {
            throw new TcpwaveException(0, "serialization failed: " + e.getMessage());
        }
    }
}
