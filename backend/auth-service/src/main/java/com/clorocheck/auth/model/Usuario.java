package com.clorocheck.auth.model;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    // Nullable during the first schema update so existing H2 users remain readable.
    // getRol() treats legacy rows without a role as OPERADOR.
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Rol rol = Rol.OPERADOR;

    protected Usuario() {
    }

    public Usuario(String nombre, String email, String passwordHash) {
        this(nombre, email, passwordHash, Rol.OPERADOR);
    }

    public Usuario(String nombre, String email, String passwordHash, Rol rol) {
        this.nombre = nombre;
        this.email = email;
        this.passwordHash = passwordHash;
        this.rol = rol == null ? Rol.OPERADOR : rol;
    }

    @PrePersist
    @PreUpdate
    private void normalizarRol() {
        if (rol == null) rol = Rol.OPERADOR;
    }

    public void actualizarPerfil(String nombre, String email) {
        this.nombre = nombre;
        this.email = email;
    }

    public void cambiarPassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void cambiarRol(Rol rol) {
        if (rol == null) throw new IllegalArgumentException("El rol es obligatorio");
        this.rol = rol;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Rol getRol() { return rol == null ? Rol.OPERADOR : rol; }
}
