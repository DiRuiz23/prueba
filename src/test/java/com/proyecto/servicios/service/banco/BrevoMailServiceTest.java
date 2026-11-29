package com.proyecto.servicios.service.banco;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BrevoMailService")
class BrevoMailServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private HttpClient httpClient;

    @Test
    @DisplayName("estaHabilitado retorna true solo cuando apiKey y senderEmail están configurados")
    void estaHabilitado_validaConfiguracion() {
        assertFalse(new BrevoMailService(httpClient, objectMapper, "", "", "sender@correo.com", "AppHasani").estaHabilitado());
        assertFalse(new BrevoMailService(httpClient, objectMapper, "", "key-123", "", "AppHasani").estaHabilitado());
        assertTrue(new BrevoMailService(httpClient, objectMapper, "", "key-123", "sender@correo.com", "AppHasani").estaHabilitado());
    }

    @Test
    @DisplayName("enviarHtml realiza POST con api-key y acepta respuesta HTTP 201")
    @SuppressWarnings("unchecked")
    void enviarHtml_cuando201_enviaSinError() throws Exception {
        HttpResponse<String> resp = mock(HttpResponse.class);
        when(resp.statusCode()).thenReturn(201);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(resp);

        BrevoMailService service = new BrevoMailService(
                httpClient, objectMapper, "https://api.brevo.com/v3/smtp/email", "key-123", "sender@correo.com", "AppHasani");

        assertDoesNotThrow(() -> service.enviarHtml("dest@correo.com", "Asunto", "<p>Hola</p>"));

        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(captor.capture(), any());
        assertEquals("POST", captor.getValue().method());
        assertEquals("key-123", captor.getValue().headers().firstValue("api-key").orElse(null));
    }

    @Test
    @DisplayName("enviarHtml lanza IllegalStateException cuando Brevo responde 401")
    @SuppressWarnings("unchecked")
    void enviarHtml_cuando401_lanzaExcepcion() throws Exception {
        HttpResponse<String> resp = mock(HttpResponse.class);
        when(resp.statusCode()).thenReturn(401);
        when(resp.body()).thenReturn("{\"message\":\"unauthorized\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(resp);

        BrevoMailService service = new BrevoMailService(
                httpClient, objectMapper, "https://api.brevo.com/v3/smtp/email", "bad-key", "sender@correo.com", "AppHasani");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.enviarHtml("dest@correo.com", "Asunto", "<p>Hola</p>"));
        assertTrue(ex.getMessage().contains("401"));
    }
}
