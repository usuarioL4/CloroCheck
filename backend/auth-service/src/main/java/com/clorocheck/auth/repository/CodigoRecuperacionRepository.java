package com.clorocheck.auth.repository;

import com.clorocheck.auth.model.CodigoRecuperacion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CodigoRecuperacionRepository extends JpaRepository<CodigoRecuperacion, Long> {
    Optional<CodigoRecuperacion> findByUsuarioId(Long usuarioId);

    /** Serializes attempts to consume the same one-time code. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CodigoRecuperacion c where c.usuarioId = :usuarioId")
    Optional<CodigoRecuperacion> findByUsuarioIdForUpdate(@Param("usuarioId") Long usuarioId);

    void deleteByUsuarioId(Long usuarioId);
}
