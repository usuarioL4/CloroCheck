package com.clorocheck.medicion.dto;

import com.clorocheck.medicion.model.EstadoCloro;
import com.clorocheck.medicion.model.Medicion;

public record MedicionResponse(Long id, String granja, String punto, double nivel, EstadoCloro estado,
                               long fechaRegistro, String accionCorrectiva, boolean fotoDisponible) {
    public static MedicionResponse de(Medicion m) {
        return new MedicionResponse(m.getId(), m.getGranja(), m.getPunto(), m.getNivel(), m.getEstado(),
                m.getFechaRegistro(), m.getAccionCorrectiva(), m.getFotoArchivo() != null);
    }
}
