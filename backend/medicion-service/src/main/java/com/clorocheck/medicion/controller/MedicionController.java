package com.clorocheck.medicion.controller;

import com.clorocheck.medicion.dto.*;
import com.clorocheck.medicion.service.MedicionService;
import com.clorocheck.medicion.service.FotoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mediciones")
@Tag(name = "Mediciones", description = "Mediciones de cloro. El servidor valida los datos y calcula el estado. Requiere JWT.")
@ApiResponse(responseCode = "401", description = "Token ausente, inválido o expirado")
public class MedicionController {

    private final MedicionService service;
    private final FotoService fotos;

    public MedicionController(MedicionService service, FotoService fotos) {
        this.service = service;
        this.fotos = fotos;
    }

    @GetMapping
    @Operation(summary = "Listar mediciones", description = "Ordenadas de la más reciente a la más antigua.")
    public List<MedicionResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar medición por id")
    @ApiResponse(responseCode = "404", description = "No existe")
    public MedicionResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar medición",
            description = "Calcula el estado (NORMAL 3.0–5.0 | ADVERTENCIA 2.0–2.99 y 5.01–6.0 | CRITICO <2.0 o >6.0). "
                    + "Si no es NORMAL, crea automáticamente una alerta en alerta-service.")
    @ApiResponse(responseCode = "400", description = "Datos inválidos (detalle por campo)")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'OPERADOR')")
    public MedicionResponse crear(@Valid @RequestBody MedicionRequest request,
                                  @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return service.crear(request, authorization);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar medición", description = "Reclasifica el estado con el nuevo nivel.")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "No existe")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'OPERADOR')")
    public MedicionResponse actualizar(@PathVariable Long id, @Valid @RequestBody MedicionRequest request,
                                      @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return service.actualizar(id, request, authorization);
    }

    @PatchMapping("/{id}/accion")
    @Operation(summary = "Registrar acción correctiva / observación")
    @ApiResponse(responseCode = "400", description = "Acción vacía o fuera de largo permitido")
    @ApiResponse(responseCode = "404", description = "No existe")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'OPERADOR')")
    public MedicionResponse actualizarAccion(@PathVariable Long id, @Valid @RequestBody ActualizarAccionRequest request) {
        return service.actualizarAccion(id, request);
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Adjuntar fotografía de una medición (JPG/PNG, máximo 5 MB)")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'OPERADOR')")
    public MedicionResponse adjuntarFoto(@PathVariable Long id, @RequestPart("archivo") MultipartFile archivo) {
        return fotos.guardar(id, archivo);
    }

    @GetMapping("/{id}/foto")
    @Operation(summary = "Consultar fotografía adjunta")
    public ResponseEntity<byte[]> obtenerFoto(@PathVariable Long id) {
        var foto = fotos.leer(id);
        return ResponseEntity.ok().contentType(foto.tipo()).body(foto.contenido());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar medición", description = "También elimina sus alertas en alerta-service.")
    @ApiResponse(responseCode = "404", description = "No existe")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public void eliminar(@PathVariable Long id,
                         @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        service.eliminar(id, authorization);
    }
}
