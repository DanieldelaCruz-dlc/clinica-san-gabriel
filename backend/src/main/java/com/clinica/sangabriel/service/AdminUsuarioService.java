package com.clinica.sangabriel.service;

import com.clinica.sangabriel.dto.AuthMessageResponse;
import com.clinica.sangabriel.dto.UsuarioAdminResponse;
import com.clinica.sangabriel.dto.UsuarioEstadoRequest;
import com.clinica.sangabriel.dto.UsuarioRolRequest;
import com.clinica.sangabriel.model.Rol;
import com.clinica.sangabriel.model.Usuario;
import com.clinica.sangabriel.repository.RolRepository;
import com.clinica.sangabriel.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminUsuarioService {
    private final UsuarioRepository usuarios;
    private final RolRepository roles;

    public AdminUsuarioService(UsuarioRepository usuarios, RolRepository roles) {
        this.usuarios = usuarios;
        this.roles = roles;
    }

    @Transactional(readOnly = true)
    public List<UsuarioAdminResponse> listarUsuarios() {
        return usuarios.findUsuariosActivosNoEliminados().stream()
                .map(this::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioAdminResponse> listarPapelera() {
        return usuarios.findByEliminadoTrueOrderByFechaEliminacionDesc().stream()
                .map(this::aRespuesta)
                .toList();
    }

    @Transactional
    public UsuarioAdminResponse actualizarEstado(Long id, UsuarioEstadoRequest request, String usernameAdmin) {
        Usuario usuario = buscarUsuario(id);
        if (Boolean.TRUE.equals(usuario.getEliminado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede cambiar el estado de un usuario en la papelera");
        }
        if (!request.estado() && esElMismoUsuario(usuario, usernameAdmin)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes desactivar tu propia cuenta");
        }
        usuario.setEstado(request.estado());
        return aRespuesta(usuarios.save(usuario));
    }

    @Transactional
    public UsuarioAdminResponse actualizarRol(Long id, UsuarioRolRequest request, String usernameAdmin) {
        Usuario usuario = buscarUsuario(id);
        if (!"ADMIN".equals(request.rol()) && esElMismoUsuario(usuario, usernameAdmin)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes quitarte el rol ADMIN");
        }
        Rol rol = roles.findByNombre(request.rol())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol solicitado no existe"));
        usuario.setRol(rol);
        return aRespuesta(usuarios.save(usuario));
    }

    @Transactional
    public AuthMessageResponse enviarAPapelera(Long id, String usernameAdmin) {
        Usuario usuario = buscarUsuario(id);
        impedirAutoaccion(usuario, usernameAdmin, "No puedes enviar tu propia cuenta a la papelera");
        usuario.setEliminado(true);
        usuario.setEstado(false);
        usuario.setFechaEliminacion(LocalDateTime.now());
        usuarios.save(usuario);
        return new AuthMessageResponse("Usuario enviado a la papelera");
    }

    @Transactional
    public AuthMessageResponse restaurar(Long id) {
        Usuario usuario = buscarUsuario(id);
        usuario.setEliminado(false);
        usuario.setEstado(true);
        usuario.setFechaEliminacion(null);
        usuarios.save(usuario);
        return new AuthMessageResponse("Usuario restaurado correctamente");
    }

    @Transactional
    public AuthMessageResponse eliminarDefinitivamente(Long id) {
        Usuario usuario = buscarUsuario(id);
        if (!Boolean.TRUE.equals(usuario.getEliminado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se pueden eliminar usuarios que están en la papelera");
        }
        usuarios.delete(usuario);
        return new AuthMessageResponse("Usuario eliminado definitivamente");
    }

    private Usuario buscarUsuario(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private boolean esElMismoUsuario(Usuario usuario, String usernameAdmin) {
        return usuario.getUsername().equals(usernameAdmin);
    }

    private void impedirAutoaccion(Usuario usuario, String usernameAdmin, String mensaje) {
        if (esElMismoUsuario(usuario, usernameAdmin)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
        }
    }

    private UsuarioAdminResponse aRespuesta(Usuario usuario) {
        return new UsuarioAdminResponse(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getNombres(),
                usuario.getApellidos(),
                usuario.getTipoDocumento(),
                usuario.getNumeroDocumento(),
                usuario.getCorreo(),
                usuario.getTelefono(),
                usuario.getRol().getNombre(),
                usuario.getEstado(),
                usuario.getFechaEliminacion());
    }
}
