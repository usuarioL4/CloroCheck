package com.clorocheck.alerta.model;

import jakarta.persistence.*;

@Entity
@Table(name = "alertas")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nullable por compatibilidad con H2 viejo; nuevas alertas llevan dueño del JWT. */
    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(nullable = false)
    private Long medicionId;

    @Column(nullable = false)
    private String granja;

    @Column(nullable = false)
    private String punto;

    @Column(nullable = false)
    private double nivel;

    @Column(nullable = false)
    private String estado;

    @Column(nullable = false)
    private long fechaCreacion;

    @Column(nullable = false)
    private boolean abierta = true;

    private String accionCorrectiva;

    private Long fechaCierre;

    protected Alerta() {
    }

    public Alerta(Long usuarioId, Long medicionId, String granja, String punto, double nivel, String estado) {
        this.usuarioId = java.util.Objects.requireNonNull(usuarioId);
        this.medicionId = medicionId;
        this.granja = granja;
        this.punto = punto;
        this.nivel = nivel;
        this.estado = estado;
        this.fechaCreacion = System.currentTimeMillis();
    }

    /** Cambia los datos de una alerta activa sin perder acción correctiva ni fecha original. */
    public void sincronizar(String granja, String punto, double nivel, String estado) {
        this.granja = granja;
        this.punto = punto;
        this.nivel = nivel;
        this.estado = estado;
    }

    public void registrarAccion(String accion) {
        this.accionCorrectiva = accion;
    }

    public void cerrar() {
        this.abierta = false;
        this.fechaCierre = System.currentTimeMillis();
    }

    public Long getUsuarioId() { return usuarioId; }
    public Long getId() { return id; }
    public Long getMedicionId() { return medicionId; }
    public String getGranja() { return granja; }
    public String getPunto() { return punto; }
    public double getNivel() { return nivel; }
    public String getEstado() { return estado; }
    public long getFechaCreacion() { return fechaCreacion; }
    public boolean isAbierta() { return abierta; }
    public String getAccionCorrectiva() { return accionCorrectiva; }
    public Long getFechaCierre() { return fechaCierre; }
}
