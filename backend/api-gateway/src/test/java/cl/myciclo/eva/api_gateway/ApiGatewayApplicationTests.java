package cl.myciclo.eva.api_gateway;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.jwt.issuer=issuer-prueba",
        "app.jwt.audience=audiencia-prueba"
})
class ApiGatewayApplicationTests {

    private static final HttpServer USUARIOS = startBackend("usuarios", 201);
    private static final HttpServer SEGUIMIENTO = startBackend("seguimiento", 200);

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void configureBackendUrls(DynamicPropertyRegistry registry) {
        registry.add("USUARIOS_SERVICE_URL", () -> backendUrl(USUARIOS));
        registry.add("SEGUIMIENTO_SERVICE_URL", () -> backendUrl(SEGUIMIENTO));
    }

    @AfterAll
    static void stopBackends() {
        USUARIOS.stop(0);
        SEGUIMIENTO.stop(0);
    }

    @Test
    void forwardsRegistrationWithItsBodyAndReturnsTheServiceStatus() throws Exception {
        String path = "/api/v1/usuarios/registro";
        String body = "{\"nombre\":\"EVA\"}";
        HttpRequest request = request(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).isEqualTo("usuarios\nPOST\n" + path + "\n" + body);
    }

    @Test
    void forwardsTrackingRequestsWithTheirQueryParameters() throws Exception {
        String path = "/api/v1/seguimiento/bitacoras?pagina=1";
        String authorization = "Bearer " + token("issuer-prueba", "audiencia-prueba", 300);

        HttpResponse<String> response = client.send(
                request(path).header("Authorization", authorization).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("seguimiento\nGET\n" + path + "\n");
        assertThat(response.headers().firstValue("X-Test-Authorization")).contains(authorization);
    }

    @Test
    void forwardsLoginWithoutAToken() throws Exception {
        HttpResponse<Void> response = client.send(
                request("/api/v1/usuarios/login").POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.discarding());

        assertThat(response.statusCode()).isEqualTo(201);
    }

    @Test
    void servesSwaggerUiWithTheTwoServicesInItsSelector() throws Exception {
        HttpRequest docsRequest = request("/docs").GET().build();
        HttpResponse<Void> redirect = client.send(docsRequest, HttpResponse.BodyHandlers.discarding());
        assertThat(redirect.statusCode()).isEqualTo(302);

        URI ui = docsRequest.uri().resolve(redirect.headers().firstValue("Location").orElseThrow());
        HttpResponse<String> page = client.send(HttpRequest.newBuilder(ui).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.body()).contains("Swagger UI");

        HttpResponse<String> config = client.send(request("/v3/api-docs/swagger-config").GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(config.statusCode()).isEqualTo(200);
        assertThat(config.body()).contains("Usuarios", "Seguimiento",
                "/docs/openapi/usuarios", "/docs/openapi/seguimiento");
    }

    @ParameterizedTest
    @ValueSource(strings = {"usuarios", "seguimiento"})
    void forwardsOpenApiDocumentationWithoutAToken(String service) throws Exception {
        HttpResponse<String> response = client.send(request("/docs/openapi/" + service).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(service.equals("usuarios") ? 201 : 200);
        assertThat(response.body()).isEqualTo(service + "\nGET\n/v3/api-docs\n");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/usuarios/perfil", "/api/v1/seguimiento/bitacoras"})
    void rejectsProtectedRequestsWithoutAToken(String path) throws Exception {
        HttpResponse<Void> response = client.send(request(path).GET().build(),
                HttpResponse.BodyHandlers.discarding());

        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void rejectsInvalidExpiredOrUnexpectedTokens() throws Exception {
        for (String jwt : new String[] {
                "token-invalido",
                token("issuer-prueba", "audiencia-prueba", -300),
                token("otro-emisor", "audiencia-prueba", 300),
                token("issuer-prueba", "otra-audiencia", 300)
        }) {
            HttpResponse<Void> response = client.send(
                    request("/api/v1/seguimiento/bitacoras").header("Authorization", "Bearer " + jwt).build(),
                    HttpResponse.BodyHandlers.discarding());
            assertThat(response.statusCode()).isEqualTo(401);
        }
    }

    private static String token(String issuer, String audience, long expiresIn) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder()
                .subject("42")
                .issuer(issuer)
                .audience(audience)
                .expirationTime(Date.from(Instant.now().plusSeconds(expiresIn)))
                .build());
        jwt.sign(new MACSigner("0123456789abcdef0123456789abcdef"));
        return jwt.serialize();
    }

    @Test
    void returnsNotFoundForAnUnconfiguredRoute() throws Exception {
        HttpResponse<Void> response = client.send(
                request("/api/v1/desconocido").GET().build(), HttpResponse.BodyHandlers.discarding());

        assertThat(response.statusCode()).isEqualTo(404);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10));
    }

    private static String backendUrl(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private static HttpServer startBackend(String name, int status) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                try (exchange) {
                    String authorization = exchange.getRequestHeaders().getFirst("Authorization");
                    if (authorization != null) {
                        exchange.getResponseHeaders().set("X-Test-Authorization", authorization);
                    }
                    String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    String result = String.join("\n", name, exchange.getRequestMethod(),
                            exchange.getRequestURI().toString(), body);
                    byte[] bytes = result.getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(status, bytes.length);
                    exchange.getResponseBody().write(bytes);
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
