package com.clinica.sangabriel.controller;

import com.clinica.sangabriel.dto.PacienteEspecialidadResponse;
import com.clinica.sangabriel.dto.PacienteMedicoResponse;
import com.clinica.sangabriel.dto.PacientePortalAtencionResponse;
import com.clinica.sangabriel.dto.PacientePortalCitaResponse;
import com.clinica.sangabriel.dto.PacientePortalPerfilResponse;
import com.clinica.sangabriel.dto.ReservarCitaPortalRequest;
import com.clinica.sangabriel.service.PacientePortalService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portal-paciente")
public class PacientePortalController {
    private final PacientePortalService portal;

    public PacientePortalController(PacientePortalService portal) {
        this.portal = portal;
    }

    @GetMapping("/perfil")
    public PacientePortalPerfilResponse perfil(Authentication autenticacion) {
        return portal.perfil(autenticacion);
    }

    @GetMapping("/especialidades")
    public List<PacienteEspecialidadResponse> especialidades() {
        return portal.especialidadesDisponibles();
    }

    @GetMapping("/medicos")
    public List<PacienteMedicoResponse> medicos(
            @RequestParam(required = false) Integer especialidadId) {
        return portal.medicosDisponibles(especialidadId);
    }

    @GetMapping("/mis-citas")
    public List<PacientePortalCitaResponse> misCitas(Authentication autenticacion) {
        return portal.misCitasPortal(autenticacion);
    }

    @PostMapping("/citas")
    public ResponseEntity<PacientePortalCitaResponse> reservar(
            Authentication autenticacion,
            @Valid @RequestBody ReservarCitaPortalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(portal.reservarDesdePortal(autenticacion, request));
    }

    @PatchMapping("/citas/{id}/cancelar")
    public PacientePortalCitaResponse cancelar(
            Authentication autenticacion,
            @PathVariable Integer id) {
        return portal.cancelarCitaPortal(autenticacion, id);
    }

    @GetMapping("/mis-atenciones")
    public List<PacientePortalAtencionResponse> misAtenciones(Authentication autenticacion) {
        return portal.misAtenciones(autenticacion);
    }
}
