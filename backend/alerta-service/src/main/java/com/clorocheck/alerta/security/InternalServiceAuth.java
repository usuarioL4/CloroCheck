package com.clorocheck.alerta.security;

import com.clorocheck.alerta.error.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalServiceAuth {
    private final byte[] key;
    public InternalServiceAuth(@Value("${app.internal-service-key}") String value) {
        this.key = value.getBytes(StandardCharsets.UTF_8);
    }
    public void check(String supplied) {
        if (supplied == null || !MessageDigest.isEqual(key, supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Operación reservada al servicio de mediciones");
        }
    }
}
