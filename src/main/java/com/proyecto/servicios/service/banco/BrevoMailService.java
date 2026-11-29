package com.proyecto.servicios.service.banco;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Envía correos transaccionales HTML mediante la API HTTP de Brevo (puerto 443),
 * permitiendo operar en entornos donde los puertos SMTP de salida están bloqueados.
 */
@Service
@Slf4j
public class BrevoMailService {

    private static final String DEFAULT_API_URL = "https://api.brevo.com/v3/smtp/email";
    private static final String DEFAULT_SENDER_NAME = "AppHasani";
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(12);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String apiUrl;
    private final String apiKey;
    private final String senderEmail;
    private final String senderName;

    @Autowired
    public BrevoMailService(
            ObjectMapper objectMapper,
            @Value("${mail.brevo.api-url:" + DEFAULT_API_URL + "}") String apiUrl,
            @Value("${mail.brevo.api-key:}") String apiKey,
            @Value("${mail.brevo.sender-email:}") String senderEmail,
            @Value("${mail.brevo.sender-name:" + DEFAULT_SENDER_NAME + "}") String senderName) {
        this(HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build(),
                objectMapper,
                apiUrl,
                apiKey,
                senderEmail,
                senderName);
    }

    BrevoMailService(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            String apiUrl,
            String apiKey,
            String senderEmail,
            String senderName) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.apiUrl = (apiUrl == null || apiUrl.isBlank()) ? DEFAULT_API_URL : apiUrl.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.senderEmail = senderEmail == null ? "" : senderEmail.trim();
        this.senderName = (senderName == null || senderName.isBlank()) ? DEFAULT_SENDER_NAME : senderName.trim();
    }

    public boolean estaHabilitado() {
        return !apiKey.isEmpty() && !senderEmail.isEmpty();
    }

    public void enviarHtml(String destinatario, String asunto, String htmlContenido) {
        if (!estaHabilitado()) {
            throw new IllegalStateException("El servicio de correo Brevo no está configurado.");
        }
        if (destinatario == null || destinatario.isBlank()) {
            throw new IllegalArgumentException("El correo destinatario es obligatorio.");
        }

        try {
            Map<String, Object> payload = Map.of(
                    "sender", Map.of(
                            "name", senderName,
                            "email", senderEmail
                    ),
                    "to", List.of(Map.of("email", destinatario.trim())),
                    "subject", asunto != null ? asunto : "Notificación — AppHasani",
                    "htmlContent", htmlContenido != null ? htmlContenido : ""
            );
            String json = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl))
                    .timeout(HTTP_TIMEOUT)
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                log.warn("Brevo rechazó el envío a {} con HTTP {}: {}",
                        destinatario, status, response.body());
                throw new IllegalStateException("Brevo respondió HTTP " + status);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Envío vía Brevo interrumpido para {}: {}", destinatario, e.getMessage());
            throw new IllegalStateException("Envío de correo interrumpido", e);
        } catch (IOException e) {
            log.warn("Error de comunicación con Brevo al enviar a {}: {}", destinatario, e.getMessage());
            throw new IllegalStateException("Error de comunicación con servicio de correo", e);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Error inesperado al enviar correo vía Brevo a {}: {}", destinatario, e.getMessage());
            throw new IllegalStateException("No se pudo enviar el correo", e);
        }
    }
}
