package com.clorocheck.medicion.service;

import com.clorocheck.medicion.client.AlertaClient;
import com.clorocheck.medicion.dto.*;
import com.clorocheck.medicion.error.ApiException;
import com.clorocheck.medicion.model.Medicion;
import com.clorocheck.medicion.repository.MedicionRepository;
import com.clorocheck.medicion.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class MedicionService {
    private static final String SIN_ACCION = "Ninguna aplicada";
    private final MedicionRepository repo;
    private final AlertaClient alertas;

    public MedicionService(MedicionRepository repo, AlertaClient alertas) {
        this.repo = repo;
        this.alertas = alertas;
    }

    @Transactional(readOnly = true)
    public List<MedicionResponse> listar() {
        return repo.findByUsuarioIdOrderByFechaRegistroDesc(CurrentUser.id()).stream()
                .map(MedicionResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public MedicionResponse buscar(Long id) { return MedicionResponse.de(obtener(id)); }

    @Transactional
    public MedicionResponse crear(MedicionRequest r, String authorization) {
        String accion = (r.accionCorrectiva() == null || r.accionCorrectiva().isBlank())
                ? SIN_ACCION : r.accionCorrectiva().trim();
        Medicion m = repo.saveAndFlush(new Medicion(CurrentUser.id(), r.granja().trim(),
                r.punto().trim(), r.nivel(), accion));
        // Siempre sincronizar: NORMAL también cierra una alerta previa si existiera.
        // Un fallo HTTP revierte esta transacción local, NO es una transacción distribuida.
        alertas.sincronizar(m, authorization);
        return MedicionResponse.de(m);
    }

    @Transactional
    public MedicionResponse actualizar(Long id, MedicionRequest r, String authorization) {
        Medicion m = obtener(id);
        m.actualizar(r.granja().trim(), r.punto().trim(), r.nivel());
        if (r.accionCorrectiva() != null && !r.accionCorrectiva().isBlank()) {
            m.registrarAccion(r.accionCorrectiva().trim());
        }
        alertas.sincronizar(m, authorization);
        return MedicionResponse.de(m);
    }

    @Transactional
    public MedicionResponse actualizarAccion(Long id, ActualizarAccionRequest r) {
        Medicion m = obtener(id);
        m.registrarAccion(r.accionCorrectiva().trim());
        return MedicionResponse.de(m);
    }

    @Transactional
    public void eliminar(Long id, String authorization) {
        Medicion m = obtener(id);
        // Nunca eliminar la medición si alerta-service no confirma el borrado.
        alertas.eliminarDeMedicion(id, authorization);
        repo.delete(m);
    }

    private Medicion obtener(Long id) {
        return repo.findByIdAndUsuarioId(id, CurrentUser.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Medición no encontrada"));
    }
}
