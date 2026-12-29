package com.example.Gestion;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.seed.demo=false",
                "app.bootstrap.admin.email=",
                "app.bootstrap.admin.password="
        }
)
class ProductionReadinessTests {

    @LocalServerPort
    private int port;

    @Test
    void actuatorHealthRespondeUpSinAutenticacion() throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/actuator/health"))
                .GET()
                .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"status\":\"UP\""), "Respuesta inesperada: " + res.body());
    }

    @Test
    void loginOcultaCuentasDemoCuandoSeedDemoEsFalse() throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                .GET()
                .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("Sistema de Gestión de Incidencias"));
        assertFalse(res.body().contains("Cuentas de demostración por organización"));
        assertFalse(res.body().contains("admin@hospital.org"));
        assertFalse(res.body().contains("superadmin@plataforma.com"));
    }
}
