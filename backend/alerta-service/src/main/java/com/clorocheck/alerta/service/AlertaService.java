package com.clorocheck.alerta.service;

import com.clorocheck.alerta.dto.*;
import com.clorocheck.alerta.error.ApiException;
import com.clorocheck.alerta.model.Alerta;
import com.clorocheck.alerta.repository.AlertaRepository;
import com.clorocheck.alerta.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class AlertaService {
    private final AlertaRepository repo;
    public AlertaService(AlertaRepository repo) { this.repo = repo; }

    @Transactional(readOnly = true)
    public List<AlertaResponse> listar() {
        return repo.findByUsuarioIdOrderByFechaCreacionDesc(CurrentUser.id()).stream()
                .map(AlertaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<AlertaResponse> listarAbiertas() {
        return repo.findByUsuarioIdAndAbiertaTrueOrderByFechaCreacionDesc(CurrentUser.id()).stream()
                .map(AlertaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public AlertaResponse buscar(Long id) { return AlertaResponse.de(obtener(id)); }

    /** Solo llamadas internas autorizadas. Si ya existe una abierta, actualizar sin duplicar. */
    public AlertaResponse crear(AlertaRequest r) { return sincronizar(r); }

    public AlertaResponse sincronizar(AlertaRequest r) {
        Long usuarioId = CurrentUser.id();
        var existente = repo.findFirstByUsuarioIdAndMedicionIdAndAbiertaTrue(usuarioId, r.medicionId());
        if ("NORMAL".equals(r.estado())) {
            existente.ifPresent(Alerta::cerrar);
            return existente.map(AlertaResponse::de).orElse(null);
        }
        Alerta alerta = existente.orElseGet(() -> new Alerta(usuarioId,
                r.medicionId(), r.granja().trim(), r.punto().trim(), r.nivel(), r.estado()));
        alerta.sincronizar(r.granja().trim(), r.punto().trim(), r.nivel(), r.estado());
        return AlertaResponse.de(repo.save(alerta));
    }

    public AlertaResponse actualizarAccion(Long id, ActualizarAccionRequest r) {
        Alerta a = obtener(id);
        a.registrarAccion(r.accionCorrectiva().trim());
        return AlertaResponse.de(a);
    }

    public AlertaResponse cerrar(Long id) {
        Alerta a = obtener(id);
        a.cerrar();
        return AlertaResponse.de(a);
    }

    public void eliminar(Long id) { repo.delete(obtener(id)); }
    public void eliminarPorMedicion(Long medicionId) {
        repo.deleteByMedicionIdAndUsuarioId(medicionId, CurrentUser.id());
    }

    private Alerta obtener(Long id) {
        return repo.findByIdAndUsuarioId(id, CurrentUser.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Alerta no encontrada"));
    }
}
