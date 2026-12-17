package com.clorocheck.auth.config;

import com.clorocheck.auth.service.AuthService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Crea/asegura una cuenta administradora fija para las demostraciones académicas.
 * Estas credenciales son públicas y NO deben reutilizarse en producción.
 */
@Component
public class AdminBootstrap implements CommandLineRunner {

    public static final String ADMIN_EMAIL = "admin@clorocheck.cl";
    public static final String ADMIN_PASSWORD = "CloroCheckAdmin2026!";

    private final AuthService authService;

    public AdminBootstrap(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void run(String... args) {
        authService.crearAdministradorInicial(ADMIN_EMAIL, ADMIN_PASSWORD);
    }
}
