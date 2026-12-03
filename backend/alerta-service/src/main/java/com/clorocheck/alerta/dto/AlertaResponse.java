package com.clorocheck.alerta.dto;

import com.clorocheck.alerta.model.Alerta;

public record AlertaResponse(Long id, Long medicionId, String granja, String punto, double nivel, String estado,
                             long fechaCreacion, boolean abierta, String accionCorrectiva, Long fechaCierre) {

    public static AlertaResponse de(Alerta a) {
        return new AlertaResponse(a.getId(), a.getMedicionId(), a.getGranja(), a.getPunto(), a.getNivel(),
                a.getEstado(), a.getFechaCreacion(), a.isAbierta(), a.getAccionCorrectiva(), a.getFechaCierre());
    }
}
