package com.clorocheck.alerta.controller;

import com.clorocheck.alerta.dto.*;
import com.clorocheck.alerta.security.InternalServiceAuth;
import com.clorocheck.alerta.service.AlertaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/alertas")
@Tag(name = "Alertas", description = "Alertas de cloro, aisladas por usuario JWT")
@ApiResponse(responseCode = "401", description = "JWT ausente o inválido")
public class AlertaController {
    private final AlertaService service;
    private final InternalServiceAuth internal;

    public AlertaController(AlertaService service, InternalServiceAuth internal) {
        this.service = service;
        this.internal = internal;
    }

    @GetMapping public List<AlertaResponse> listar() { return service.listar(); }
    @GetMapping("/abiertas") public List<AlertaResponse> listarAbiertas() { return service.listarAbiertas(); }
    @GetMapping("/{id}") public AlertaResponse buscar(@PathVariable Long id) { return service.buscar(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear alerta (solo comunicación interna)")
    public AlertaResponse crear(@Valid @RequestBody AlertaRequest request,
                                @RequestHeader(value = "X-Internal-Service-Key", required = false) String key) {
        internal.check(key);
        return service.crear(request);
    }

    @PutMapping("/medicion/{medicionId}/sincronizar")
    @Operation(summary = "Crear/actualizar/cerrar alerta según el nivel (solo interno)")
    public AlertaResponse sincronizar(@PathVariable Long medicionId,
                                      @Valid @RequestBody AlertaRequest request,
                                      @RequestHeader(value = "X-Internal-Service-Key", required = false) String key) {
        internal.check(key);
        if (!medicionId.equals(request.medicionId())) {
            throw new com.clorocheck.alerta.error.ApiException(HttpStatus.BAD_REQUEST, "medicionId no coincide");
        }
        return service.sincronizar(request);
    }

    @PatchMapping("/{id}/accion")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'OPERADOR')")
    public AlertaResponse actualizarAccion(@PathVariable Long id, @Valid @RequestBody ActualizarAccionRequest request) {
        return service.actualizarAccion(id, request);
    }

    @PatchMapping("/{id}/cerrar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR')")
    public AlertaResponse cerrar(@PathVariable Long id) { return service.cerrar(id); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public void eliminar(@PathVariable Long id) { service.eliminar(id); }

    @DeleteMapping("/medicion/{medicionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar alertas de medición (solo interno)")
    public void eliminarPorMedicion(@PathVariable Long medicionId,
                                    @RequestHeader(value = "X-Internal-Service-Key", required = false) String key) {
        internal.check(key);
        service.eliminarPorMedicion(medicionId);
    }
}
