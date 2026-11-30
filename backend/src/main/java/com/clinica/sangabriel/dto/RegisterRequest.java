package com.clinica.sangabriel.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RegisterRequest {
    @NotBlank
    @Pattern(regexp = "D\\.N\\.I\\.|Carnet de Extranjería|Pasaporte")
    private String tipoDocumento;

    @NotBlank
    @Size(max = 20)
    @Pattern(regexp = "[a-zA-Z0-9- ]{5,30}")
    private String numeroDocumento;

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = "[\\p{L}][\\p{L}\\p{M} .'-]{1,99}")
    private String nombres;

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = "[\\p{L}][\\p{L}\\p{M} .'-]{1,99}")
    private String apellidos;

    @NotNull
    @PastOrPresent
    private LocalDate fechaNacimiento;

    @NotBlank
    @Email
    @Size(max = 100)
    private String correo;

    @NotBlank
    @Pattern(regexp = "[0-9]{9}")
    private String telefono;

    @NotBlank
    @Size(min = 8, max = 72)
    private String password;

    @AssertTrue(message = "Debe aceptar los Términos y Condiciones de Uso")
    private boolean terminos;

    @AssertTrue(message = "Debe autorizar el tratamiento de datos personales")
    private boolean datosPersonales;

    public void setTipoDocumento(String tipoDocumento) {
        this.tipoDocumento = tipoDocumento == null ? null : tipoDocumento.trim();
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento == null ? null : numeroDocumento.trim();
    }

    public void setNombres(String nombres) {
        this.nombres = nombres == null ? null : nombres.trim();
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos == null ? null : apellidos.trim();
    }

    public void setCorreo(String correo) {
        this.correo = correo == null ? null : correo.trim();
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono == null ? null : telefono.trim();
    }
}
