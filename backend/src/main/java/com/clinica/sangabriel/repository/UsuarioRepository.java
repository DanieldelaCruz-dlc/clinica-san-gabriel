package com.clinica.sangabriel.repository;

import com.clinica.sangabriel.model.Usuario;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByCorreoIgnoreCaseOrUsernameIgnoreCase(String correo, String username);

    Optional<Usuario> findByNumeroDocumentoAndFechaNacimiento(String numeroDocumento, LocalDate fechaNacimiento);

    Boolean existsByUsername(String username);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByNumeroDocumento(String numeroDocumento);

    @Query("SELECT u FROM Usuario u WHERE u.eliminado = false OR u.eliminado IS NULL ORDER BY u.id ASC")
    List<Usuario> findUsuariosActivosNoEliminados();

    List<Usuario> findByEliminadoTrueOrderByFechaEliminacionDesc();
}