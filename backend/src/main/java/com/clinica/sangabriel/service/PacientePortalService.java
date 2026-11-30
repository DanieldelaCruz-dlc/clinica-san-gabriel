package com.clinica.sangabriel.service;

import com.clinica.sangabriel.dto.CitaRequest;
import com.clinica.sangabriel.dto.CitaResponse;
import com.clinica.sangabriel.dto.PacienteCitaResponse;
import com.clinica.sangabriel.dto.PacienteEspecialidadResponse;
import com.clinica.sangabriel.dto.PacienteMedicoResponse;
import com.clinica.sangabriel.dto.PacientePortalAtencionResponse;
import com.clinica.sangabriel.dto.PacientePortalCitaResponse;
import com.clinica.sangabriel.dto.PacientePortalPerfilResponse;
import com.clinica.sangabriel.dto.ReservarCitaPortalRequest;
import com.clinica.sangabriel.dto.ReservarCitaPacienteRequest;
import com.clinica.sangabriel.model.Atencion;
import com.clinica.sangabriel.model.Cita;
import com.clinica.sangabriel.model.Medico;
import com.clinica.sangabriel.model.Paciente;
import com.clinica.sangabriel.model.Usuario;
import com.clinica.sangabriel.repository.AtencionRepository;
import com.clinica.sangabriel.repository.CitaRepository;
import com.clinica.sangabriel.repository.EspecialidadRepository;
import com.clinica.sangabriel.repository.MedicoRepository;
import com.clinica.sangabriel.repository.PacienteRepository;
import com.clinica.sangabriel.repository.UsuarioRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PacientePortalService {
    private final UsuarioRepository usuarios;
    private final PacienteRepository pacientes;
    private final EspecialidadRepository especialidades;
    private final MedicoRepository medicos;
    private final CitaRepository citas;
    private final AtencionRepository atenciones;
    private final CitaService citaService;
    private final String sede;

    public PacientePortalService(
            UsuarioRepository usuarios,
            PacienteRepository pacientes,
            EspecialidadRepository especialidades,
            MedicoRepository medicos,
            CitaRepository citas,
            AtencionRepository atenciones,
            CitaService citaService,
            @Value("${portal.paciente.sede:Sede Principal - Lima Norte}") String sede) {
        this.usuarios = usuarios;
        this.pacientes = pacientes;
        this.especialidades = especialidades;
        this.medicos = medicos;
        this.citas = citas;
        this.atenciones = atenciones;
        this.citaService = citaService;
        this.sede = sede;
    }

    @Transactional
    public List<PacienteCitaResponse> misCitas(String username) {
        Paciente paciente = obtenerPaciente(username);
        return citas.findByPaciente_IdPacienteOrderByFechaCitaDescHoraCitaDesc(paciente.getIdPaciente())
                .stream()
                .map(PacienteCitaResponse::desde)
                .toList();
    }

    @Transactional
    public PacientePortalPerfilResponse perfil(Authentication autenticacion) {
        Usuario usuario = buscarUsuario(autenticacion.getName());
        Paciente paciente = obtenerPaciente(autenticacion);
        return new PacientePortalPerfilResponse(
                paciente.getNombres(),
                paciente.getApellidos(),
                usuario.getTipoDocumento() == null ? "D.N.I." : usuario.getTipoDocumento(),
                paciente.getDni(),
                paciente.getFechaNacimiento(),
                usuario.getCorreo() == null ? paciente.getCorreo() : usuario.getCorreo(),
                usuario.getTelefono() == null ? paciente.getTelefono() : usuario.getTelefono(),
                paciente.getDireccion(),
                sede,
                Boolean.TRUE.equals(usuario.getEstado()) && !Boolean.TRUE.equals(usuario.getEliminado())
                        ? "Activo"
                        : "Inactivo");
    }

    @Transactional
    public Paciente obtenerPaciente(Authentication autenticacion) {
        if (autenticacion == null || autenticacion.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida");
        }
        return obtenerPaciente(autenticacion.getName());
    }

    @Transactional(readOnly = true)
    public List<PacienteEspecialidadResponse> especialidadesDisponibles() {
        return especialidades.findAll().stream()
                .filter(especialidad -> Boolean.TRUE.equals(especialidad.getEstado()))
                .map(PacienteEspecialidadResponse::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PacienteMedicoResponse> medicosDisponibles(Integer idEspecialidad) {
        return medicos.findAll().stream()
                .filter(medico -> Boolean.TRUE.equals(medico.getEstado()))
                .filter(medico -> Boolean.TRUE.equals(medico.getEspecialidad().getEstado()))
                .filter(medico -> idEspecialidad == null
                        || medico.getEspecialidad().getIdEspecialidad().equals(idEspecialidad))
                .map(PacienteMedicoResponse::desde)
                .toList();
    }

    @Transactional
    public CitaResponse reservar(String username, ReservarCitaPacienteRequest request) {
        Paciente paciente = obtenerPaciente(username);
        return citaService.registrar(new CitaRequest(
                paciente.getIdPaciente(),
                request.idMedico(),
                request.fechaCita(),
                request.horaCita(),
                request.motivoConsulta()));
    }

    @Transactional
    public PacienteCitaResponse cancelar(String username, Integer idCita) {
        Paciente paciente = obtenerPaciente(username);
        Cita cita = citas.bloquearPorId(idCita)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La cita no existe"));
        if (!cita.getPaciente().getIdPaciente().equals(paciente.getIdPaciente())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La cita no existe");
        }
        if (cita.getEstado() != Cita.EstadoCita.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo puedes cancelar citas pendientes");
        }
        cita.setEstado(Cita.EstadoCita.CANCELADA);
        return PacienteCitaResponse.desde(citas.saveAndFlush(cita));
    }

    @Transactional
    public List<PacientePortalCitaResponse> misCitasPortal(Authentication autenticacion) {
        Paciente paciente = obtenerPaciente(autenticacion);
        return citas.findByPaciente_IdPacienteOrderByFechaCitaDescHoraCitaDesc(paciente.getIdPaciente())
                .stream()
                .map(PacientePortalCitaResponse::desde)
                .toList();
    }

    @Transactional
    public PacientePortalCitaResponse reservarDesdePortal(
            Authentication autenticacion, ReservarCitaPortalRequest request) {
        if (!Boolean.TRUE.equals(request.consentimientoAceptado())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Debes aceptar el consentimiento informado para reservar la cita");
        }
        Paciente paciente = obtenerPaciente(autenticacion);
        Medico medico = medicos.findById(request.idMedico())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El médico no existe"));
        if (!medico.getEspecialidad().getIdEspecialidad().equals(request.idEspecialidad())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El médico no pertenece a la especialidad seleccionada");
        }
        if (!Boolean.TRUE.equals(medico.getEstado())
                || !Boolean.TRUE.equals(medico.getEspecialidad().getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El médico o su especialidad están inactivos");
        }

        CitaResponse creada = citaService.registrarDesdePortal(
                new CitaRequest(
                        paciente.getIdPaciente(),
                        request.idMedico(),
                        request.fechaCita(),
                        request.horaCita(),
                        request.motivoConsulta()),
                request.modalidad());
        Cita cita = citas.findById(creada.idCita())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo recuperar la cita creada"));
        return PacientePortalCitaResponse.desde(cita);
    }

    @Transactional
    public PacientePortalCitaResponse cancelarCitaPortal(Authentication autenticacion, Integer idCita) {
        Paciente paciente = obtenerPaciente(autenticacion);
        Cita cita = citas.bloquearPorId(idCita)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La cita no existe"));
        if (!cita.getPaciente().getIdPaciente().equals(paciente.getIdPaciente())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La cita no existe");
        }
        if (cita.getEstado() != Cita.EstadoCita.PENDIENTE
                && cita.getEstado() != Cita.EstadoCita.CONFIRMADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo puedes cancelar citas pendientes o confirmadas");
        }
        cita.setEstado(Cita.EstadoCita.CANCELADA);
        return PacientePortalCitaResponse.desde(citas.saveAndFlush(cita));
    }

    @Transactional
    public List<PacientePortalAtencionResponse> misAtenciones(Authentication autenticacion) {
        Paciente paciente = obtenerPaciente(autenticacion);
        List<Atencion> historial = atenciones
                .findByCita_Paciente_IdPacienteOrderByFechaHoraAtencionDescIdAtencionDesc(
                        paciente.getIdPaciente());
        return historial.stream()
                .map(PacientePortalAtencionResponse::desde)
                .toList();
    }

    private Usuario buscarUsuario(String username) {
        return usuarios.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida"));
    }

    private Paciente obtenerPaciente(String username) {
        Usuario usuario = buscarUsuario(username);
        String documento = usuario.getNumeroDocumento() == null || usuario.getNumeroDocumento().isBlank()
                ? usuario.getUsername()
                : usuario.getNumeroDocumento().trim();
        if ((usuario.getTipoDocumento() != null && !"D.N.I.".equals(usuario.getTipoDocumento()))
                || !documento.matches("[0-9]{8}")) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Tu documento aún no puede asociarse a una ficha clínica. Contacta con admisión.");
        }
        return pacientes.findByDni(documento).orElseGet(() -> crearFichaPaciente(usuario, documento));
    }

    private Paciente crearFichaPaciente(Usuario usuario, String documento) {
        if (usuario.getNombres() == null || usuario.getApellidos() == null
                || usuario.getFechaNacimiento() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Completa tus datos personales con admisión para crear la ficha clínica");
        }
        Paciente paciente = new Paciente();
        paciente.setDni(documento);
        paciente.setNombres(usuario.getNombres());
        paciente.setApellidos(usuario.getApellidos());
        paciente.setFechaNacimiento(usuario.getFechaNacimiento());
        paciente.setCorreo(usuario.getCorreo());
        paciente.setTelefono(usuario.getTelefono());
        return pacientes.saveAndFlush(paciente);
    }
}
