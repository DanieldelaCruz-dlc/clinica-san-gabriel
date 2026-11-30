package com.clinica.sangabriel.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
@Data
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private Boolean estado = true;

    @Column(name = "eliminado", nullable = true)
    private Boolean eliminado = false;

    @Column(name = "fecha_eliminacion", nullable = true)
    private LocalDateTime fechaEliminacion;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "rol_id", nullable = false)
    private Rol rol;

    @Column(name = "nombres", nullable = true, length = 100)
    private String nombres;

    @Column(name = "apellidos", nullable = true, length = 100)
    private String apellidos;

    @Column(name = "correo", nullable = true, unique = true, length = 100)
    private String correo;

    @Column(name = "telefono", nullable = true, length = 15)
    private String telefono;

    @Column(name = "tipo_documento", nullable = true, length = 40)
    private String tipoDocumento;

    @Column(name = "numero_documento", nullable = true, unique = true, length = 20)
    private String numeroDocumento;

    @Column(name = "fecha_nacimiento", nullable = true)
    private LocalDate fechaNacimiento;

    @Column(name = "fecha_aceptacion_terminos", nullable = true)
    private LocalDateTime fechaAceptacionTerminos;

    @Column(name = "fecha_autorizacion_datos", nullable = true)
    private LocalDateTime fechaAutorizacionDatos;

    public Usuario(Long id, String username, String password, Boolean estado, Rol rol) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.estado = estado;
        this.rol = rol;
    }
}