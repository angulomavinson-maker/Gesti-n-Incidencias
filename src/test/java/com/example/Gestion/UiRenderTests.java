package com.example.Gestion;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UiRenderTests {

    private static final Pattern CSRF_PATTERN =
            Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"");

    @LocalServerPort
    private int port;

    @Test
    void aislamientoHospitalVsRestauranteYVistasAdmin() throws Exception {
        // 1. Sesión en Hospital Central (SALUD)
        HttpClient hospitalAdmin = nuevoCliente();
        String loginHtml = get(hospitalAdmin, "/login");
        assertTrue(loginHtml.contains("bg-zinc-950"));
        assertTrue(loginHtml.contains("Sistema de Gestión de Incidencias"));

        login(hospitalAdmin, "admin@hospital.org", "admin123", loginHtml);

        String dashHospital = get(hospitalAdmin, "/dashboard");
        assertTrue(dashHospital.contains("Hospital Central"));
        assertTrue(dashHospital.contains("Dashboard de Gestión"));
        assertTrue(dashHospital.contains("estadoChart"));
        assertTrue(dashHospital.contains("Actividad Reciente"));
        assertTrue(dashHospital.contains("UCI Adultos"));
        assertFalse(dashHospital.contains("Cuarto Frío 1"));
        assertFalse(dashHospital.contains("Restaurante Sabores"));

        String formHospital = get(hospitalAdmin, "/incidencias/nueva");
        assertTrue(formHospital.contains("UCI Adultos"));
        assertTrue(formHospital.contains("Quirófano 2"));
        assertTrue(formHospital.contains("Falla monitor vital"));
        assertFalse(formHospital.contains("Cuarto Frío 1"));
        assertFalse(formHospital.contains("Fuga de gas"));

        assertTrue(get(hospitalAdmin, "/admin/asignaciones").contains("Asignar Incidencias"));
        assertTrue(get(hospitalAdmin, "/admin/usuarios").contains("Gestión de Usuarios"));
        assertTrue(get(hospitalAdmin, "/admin/reportes").contains("Reportes"));

        // Intento de acceso cruzado a incidencia del Restaurante (#4) -> 403 Forbidden
        HttpResponse<String> cruce = sendGet(hospitalAdmin, "/incidencias/4");
        assertEquals(403, cruce.statusCode());

        // Logout con CSRF
        String csrf = extraerCsrf(dashHospital);
        HttpRequest logoutReq = HttpRequest.newBuilder(uri("/logout"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("_csrf=" + encode(csrf)))
                .build();
        HttpResponse<String> logoutRes = hospitalAdmin.send(logoutReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, logoutRes.statusCode());
        assertTrue(logoutRes.uri().toString().contains("/login?logout=true"));

        // 2. Sesión en Restaurante Sabores (RESTAURANTE)
        HttpClient restReportante = nuevoCliente();
        login(restReportante, "reportante@restaurante.com", "reportante123", get(restReportante, "/login"));

        String dashRest = get(restReportante, "/dashboard");
        assertTrue(dashRest.contains("Restaurante Sabores"));
        assertTrue(dashRest.contains("Panel de Reportante"));
        assertFalse(dashRest.contains("UCI Adultos"));
        assertFalse(dashRest.contains("/admin/usuarios"));

        String formRest = get(restReportante, "/incidencias/nueva");
        assertTrue(formRest.contains("Cuarto Frío 1"));
        assertTrue(formRest.contains("Estación Caliente"));
        assertTrue(formRest.contains("Fuga de gas"));
        assertTrue(formRest.contains("Falla de refrigeración"));
        assertFalse(formRest.contains("UCI Adultos"));
        assertFalse(formRest.contains("Falla monitor vital"));

        // Intento de acceso cruzado a incidencia del Hospital (#1) -> 403 Forbidden
        assertEquals(403, sendGet(restReportante, "/incidencias/1").statusCode());
    }

    @Test
    void vistasTecnicoYSuperAdminFuncionanCorrectamente() throws Exception {
        HttpClient tecnicoClient = nuevoCliente();
        login(tecnicoClient, "tecnico@hospital.org", "tecnico123", get(tecnicoClient, "/login"));

        String techDash = get(tecnicoClient, "/dashboard");
        assertTrue(techDash.contains("Hospital Central"));
        assertTrue(techDash.contains("/tecnico/mis-incidencias"));
        assertFalse(techDash.contains("/admin/usuarios"));
        assertTrue(get(tecnicoClient, "/tecnico/mis-incidencias").contains("Mis Incidencias Asignadas"));

        HttpClient superAdmin = nuevoCliente();
        login(superAdmin, "superadmin@plataforma.com", "super123", get(superAdmin, "/login"));
        String orgsHtml = get(superAdmin, "/superadmin/organizaciones");
        assertTrue(orgsHtml.contains("Hospital Central"));
        assertTrue(orgsHtml.contains("Restaurante Sabores"));
    }

    private HttpClient nuevoCliente() {
        return HttpClient.newBuilder()
                .cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private HttpResponse<String> sendGet(HttpClient client, String path) throws Exception {
        return client.send(
                HttpRequest.newBuilder(uri(path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private String get(HttpClient client, String path) throws Exception {
        HttpResponse<String> res = sendGet(client, path);
        assertEquals(200, res.statusCode(), "Error HTTP al cargar " + path);
        return res.body();
    }

    private void login(HttpClient client, String correo, String clave, String loginHtml) throws Exception {
        String csrf = extraerCsrf(loginHtml);
        String body = "username=" + encode(correo)
                + "&password=" + encode(clave)
                + "&_csrf=" + encode(csrf);
        HttpRequest req = HttpRequest.newBuilder(uri("/authenticate"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, res.statusCode());
        assertTrue(res.uri().toString().contains("/dashboard")
                || res.uri().toString().contains("/superadmin/organizaciones"),
                "No redirigió tras login para " + correo + ": " + res.uri());
    }

    private String extraerCsrf(String html) {
        Matcher m = CSRF_PATTERN.matcher(html);
        assertTrue(m.find(), "No se encontró token _csrf en la vista");
        return m.group(1);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
