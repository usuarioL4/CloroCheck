package com.clorocheck.medicion.model;

import jakarta.persistence.*;

@Entity
@Table(name = "mediciones")
public class Medicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nullable solo para migrar bases H2 antiguas; registros nuevos SIEMPRE llevan dueño. */
    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(nullable = false)
    private String granja;

    @Column(nullable = false)
    private String punto;

    @Column(nullable = false)
    private double nivel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCloro estado;

    @Column(nullable = false)
    private long fechaRegistro;

    private String accionCorrectiva;

    /** Foto adjunta almacenada por el backend (nombre generado, nunca ruta enviada por usuario). */
    @Column(name = "foto_archivo")
    private String fotoArchivo;

    protected Medicion() {
    }

    public Medicion(Long usuarioId, String granja, String punto, double nivel, String accionCorrectiva) {
        this.usuarioId = java.util.Objects.requireNonNull(usuarioId);
        this.fechaRegistro = System.currentTimeMillis();
        actualizar(granja, punto, nivel);
        this.accionCorrectiva = accionCorrectiva;
    }

    /** Cada cambio de nivel reclasifica el estado. */
    public void actualizar(String granja, String punto, double nivel) {
        this.granja = granja;
        this.punto = punto;
        this.nivel = nivel;
        this.estado = EstadoCloro.desdeNivel(nivel);
    }

    public void registrarFoto(String nombre) { this.fotoArchivo = nombre; }

    public void registrarAccion(String accion) {
        this.accionCorrectiva = accion;
    }

    public Long getUsuarioId() { return usuarioId; }
    public Long getId() { return id; }
    public String getGranja() { return granja; }
    public String getPunto() { return punto; }
    public double getNivel() { return nivel; }
    public EstadoCloro getEstado() { return estado; }
    public long getFechaRegistro() { return fechaRegistro; }
    public String getAccionCorrectiva() { return accionCorrectiva; }
    public String getFotoArchivo() { return fotoArchivo; }
}
