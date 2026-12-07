package com.cloudspend.backend.motor;

import com.cloudspend.backend.exception.MotorAnaliticoException;
import com.cloudspend.backend.motor.MotorApi.AnalisisRespuesta;
import com.cloudspend.backend.motor.MotorApi.AnalisisSolicitud;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;

/** Cliente HTTP del motor analítico (FastAPI). Convierte los fallos de comunicación en MotorAnaliticoException. */
@Component
public class MotorAnaliticoClient {

    private final RestClient restClient;
    private final String url;

    public MotorAnaliticoClient(@Value("${motor.url:http://localhost:8000}") String url,
                                @Value("${motor.timeout-segundos:60}") int timeoutSegundos) {
        // HTTP/1.1 explícito: uvicorn no habla HTTP/2 y el cliente de Java lo intentaría por defecto.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(httpClient);
        fabrica.setReadTimeout(Duration.ofSeconds(timeoutSegundos));
        this.url = url;
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }

    public AnalisisRespuesta analizar(AnalisisSolicitud solicitud) {
        AnalisisRespuesta respuesta;
        try {
            respuesta = restClient.post()
                    .uri("/analyze")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(solicitud)
                    .retrieve()
                    .body(AnalisisRespuesta.class);
        } catch (ResourceAccessException e) {
            throw new MotorAnaliticoException(503, "No se pudo comunicar con el motor analítico en " + url
                    + ". Verifica que esté levantado (uvicorn app.main:app --port 8000) o que no haya excedido el tiempo.");
        } catch (RestClientResponseException e) {
            String cuerpo = e.getResponseBodyAsString();
            if (cuerpo.length() > 500) {
                cuerpo = cuerpo.substring(0, 500) + "...";
            }
            throw new MotorAnaliticoException(502, "El motor analítico respondió " + e.getStatusCode().value()
                    + ": " + cuerpo);
        }
        if (respuesta == null || respuesta.alertas() == null || respuesta.recomendaciones() == null) {
            throw new MotorAnaliticoException(502, "El motor analítico devolvió una respuesta vacía o incompleta.");
        }
        return respuesta;
    }
}
