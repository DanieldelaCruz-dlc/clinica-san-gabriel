package com.clinica.sangabriel.controller;

import com.clinica.sangabriel.dto.CitaResponse;
import com.clinica.sangabriel.dto.PacienteCitaResponse;
import com.clinica.sangabriel.dto.PacienteEspecialidadResponse;
import com.clinica.sangabriel.dto.PacienteMedicoResponse;
import com.clinica.sangabriel.dto.ReservarCitaPacienteRequest;
import com.clinica.sangabriel.service.PacientePortalService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/paciente")
public class PortalPacienteController {
    private final PacientePortalService portal;

    public PortalPacienteController(PacientePortalService portal) {
        this.portal = portal;
    }

    @GetMapping("/mis-citas")
    public List<PacienteCitaResponse> misCitas(Authentication autenticacion) {
        return portal.misCitas(autenticacion.getName());
    }

    @GetMapping("/especialidades")
    public List<PacienteEspecialidadResponse> especialidades() {
        return portal.especialidadesDisponibles();
    }

    @GetMapping("/medicos")
    public List<PacienteMedicoResponse> medicos(
            @RequestParam(required = false) Integer idEspecialidad) {
        return portal.medicosDisponibles(idEspecialidad);
    }

    @PostMapping("/reservar")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse reservar(
            Authentication autenticacion,
            @Valid @RequestBody ReservarCitaPacienteRequest request) {
        return portal.reservar(autenticacion.getName(), request);
    }

    @PatchMapping("/mis-citas/{id}/cancelar")
    public PacienteCitaResponse cancelar(
            Authentication autenticacion,
            @PathVariable Integer id) {
        return portal.cancelar(autenticacion.getName(), id);
    }
}
