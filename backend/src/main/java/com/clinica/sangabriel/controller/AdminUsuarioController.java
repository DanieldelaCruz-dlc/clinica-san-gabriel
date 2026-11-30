package com.clinica.sangabriel.controller;

import com.clinica.sangabriel.dto.AuthMessageResponse;
import com.clinica.sangabriel.dto.UsuarioAdminResponse;
import com.clinica.sangabriel.dto.UsuarioEstadoRequest;
import com.clinica.sangabriel.dto.UsuarioRolRequest;
import com.clinica.sangabriel.service.AdminUsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/usuarios")
public class AdminUsuarioController {
    private final AdminUsuarioService usuarios;

    public AdminUsuarioController(AdminUsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    public List<UsuarioAdminResponse> listarUsuarios() {
        return usuarios.listarUsuarios();
    }

    @GetMapping("/papelera")
    public List<UsuarioAdminResponse> listarPapelera() {
        return usuarios.listarPapelera();
    }

    @PatchMapping("/{id}/estado")
    public UsuarioAdminResponse actualizarEstado(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioEstadoRequest request,
            Authentication autenticacion) {
        return usuarios.actualizarEstado(id, request, autenticacion.getName());
    }

    @PatchMapping("/{id}/rol")
    public UsuarioAdminResponse actualizarRol(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioRolRequest request,
            Authentication autenticacion) {
        return usuarios.actualizarRol(id, request, autenticacion.getName());
    }

    @DeleteMapping("/{id}")
    public AuthMessageResponse enviarAPapelera(@PathVariable Long id, Authentication autenticacion) {
        return usuarios.enviarAPapelera(id, autenticacion.getName());
    }

    @PatchMapping("/{id}/restaurar")
    public AuthMessageResponse restaurar(@PathVariable Long id) {
        return usuarios.restaurar(id);
    }

    @DeleteMapping("/{id}/definitivo")
    public AuthMessageResponse eliminarDefinitivamente(@PathVariable Long id) {
        return usuarios.eliminarDefinitivamente(id);
    }
}
