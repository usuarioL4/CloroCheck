package com.clorocheck.alerta.repository;

import com.clorocheck.alerta.model.Alerta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {
    List<Alerta> findByUsuarioIdOrderByFechaCreacionDesc(Long usuarioId);
    List<Alerta> findByUsuarioIdAndAbiertaTrueOrderByFechaCreacionDesc(Long usuarioId);
    Optional<Alerta> findByIdAndUsuarioId(Long id, Long usuarioId);
    Optional<Alerta> findFirstByUsuarioIdAndMedicionIdAndAbiertaTrue(Long usuarioId, Long medicionId);
    void deleteByMedicionIdAndUsuarioId(Long medicionId, Long usuarioId);
}
