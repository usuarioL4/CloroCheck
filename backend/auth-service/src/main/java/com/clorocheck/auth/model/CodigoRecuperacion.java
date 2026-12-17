package com.clorocheck.auth.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Stores only a SHA-256 digest of a one-time password recovery code. */
@Entity
@Table(name = "codigos_recuperacion")
public class CodigoRecuperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false, unique = true)
    private Long usuarioId;

    @Column(name = "codigo_hash", nullable = false, length = 64)
    private String codigoHash;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    protected CodigoRecuperacion() {
    }

    public CodigoRecuperacion(Long usuarioId, String codigoHash, Instant expiraEn) {
        this.usuarioId = usuarioId;
        this.codigoHash = codigoHash;
        this.expiraEn = expiraEn;
    }

    public void renovar(String codigoHash, Instant expiraEn) {
        this.codigoHash = codigoHash;
        this.expiraEn = expiraEn;
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getCodigoHash() { return codigoHash; }
    public Instant getExpiraEn() { return expiraEn; }
}
