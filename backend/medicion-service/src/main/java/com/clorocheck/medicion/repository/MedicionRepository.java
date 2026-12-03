package com.clorocheck.medicion.repository;

import com.clorocheck.medicion.model.Medicion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MedicionRepository extends JpaRepository<Medicion, Long> {
    List<Medicion> findByUsuarioIdOrderByFechaRegistroDesc(Long usuarioId);
    Optional<Medicion> findByIdAndUsuarioId(Long id, Long usuarioId);
}
