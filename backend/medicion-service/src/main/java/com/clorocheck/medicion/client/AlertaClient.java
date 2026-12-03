package com.clorocheck.medicion.client;

import com.clorocheck.medicion.error.ApiException;
import com.clorocheck.medicion.model.Medicion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import java.util.Map;

/** Sincronización idempotente; errores propagados para evitar confirmar escrituras incompletas. */
@Component
public class AlertaClient {
    private final RestClient http;
    private final String internalKey;

    public AlertaClient(@Value("${services.alerta.url}") String baseUrl,
                        @Value("${app.internal-service-key}") String internalKey) {
        this.http = RestClient.builder().baseUrl(baseUrl).build();
        this.internalKey = internalKey;
    }

    public void sincronizar(Medicion m, String authorization) {
        try {
            http.put().uri("/api/v1/alertas/medicion/{id}/sincronizar", m.getId())
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .header("X-Internal-Service-Key", internalKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("medicionId", m.getId(), "granja", m.getGranja(),
                            "punto", m.getPunto(), "nivel", m.getNivel(), "estado", m.getEstado().name()))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible sincronizar alertas. Vuelve a intentarlo.");
        }
    }

    public void eliminarDeMedicion(Long medicionId, String authorization) {
        try {
            http.delete().uri("/api/v1/alertas/medicion/{id}", medicionId)
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .header("X-Internal-Service-Key", internalKey)
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible eliminar las alertas. Vuelve a intentarlo.");
        }
    }
}
