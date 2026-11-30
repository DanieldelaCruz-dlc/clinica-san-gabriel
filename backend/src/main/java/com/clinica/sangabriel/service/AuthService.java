package com.clinica.sangabriel.service;

import com.clinica.sangabriel.dto.AuthMessageResponse;
import com.clinica.sangabriel.dto.RecoverDataRequest;
import com.clinica.sangabriel.dto.RecoverEmailRequest;
import com.clinica.sangabriel.dto.RecoveryCodeResponse;
import com.clinica.sangabriel.dto.RegisterRequest;
import com.clinica.sangabriel.dto.RegisterResponse;
import com.clinica.sangabriel.dto.ResetPasswordRequest;
import com.clinica.sangabriel.model.Paciente;
import com.clinica.sangabriel.model.Rol;
import com.clinica.sangabriel.model.Usuario;
import com.clinica.sangabriel.repository.PacienteRepository;
import com.clinica.sangabriel.repository.RolRepository;
import com.clinica.sangabriel.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final Duration CODE_LIFETIME = Duration.ofMinutes(15);
    private static final Duration REQUEST_COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final int MAX_TRACKED_REQUESTS = 10_000;
    private static final String RECOVERY_MESSAGE =
            "Si los datos permiten validar una cuenta, recibirás instrucciones para continuar.";

    private final UsuarioRepository usuarios;
    private final PacienteRepository pacientes;
    private final RolRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final RecoveryEmailSender emailSender;
    private final Environment environment;
    private final boolean debugCodeConfigured;
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentHashMap<String, RecoveryChallenge> recoveryCodes = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Instant> requestTimes = new ConcurrentHashMap<>();

    public AuthService(
            UsuarioRepository usuarios,
            PacienteRepository pacientes,
            RolRepository roles,
            PasswordEncoder passwordEncoder,
            RecoveryEmailSender emailSender,
            Environment environment,
            @Value("${auth.recovery.debug-code.enabled:false}") boolean debugCodeConfigured) {
        this.usuarios = usuarios;
        this.pacientes = pacientes;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.emailSender = emailSender;
        this.environment = environment;
        this.debugCodeConfigured = debugCodeConfigured;
    }

    @Transactional
    public RegisterResponse registrar(RegisterRequest request) {
        String documento = normalizarDocumento(request.getNumeroDocumento());
        String correo = request.getCorreo().trim().toLowerCase(Locale.ROOT);
        boolean dni = "D.N.I.".equals(request.getTipoDocumento());
        if (dni ? !documento.matches("[0-9]{8}") : !documento.matches("[a-zA-Z0-9-]{5,20}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El número de documento no tiene un formato válido");
        }
        if (usuarios.existsByUsername(documento) || usuarios.existsByNumeroDocumento(documento)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El número de documento ya está registrado");
        }
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo electrónico ya está en uso");
        }

        Rol rolPaciente = roles.findByNombre("PACIENTE").orElseGet(() -> {
            Rol nuevoRol = new Rol();
            nuevoRol.setNombre("PACIENTE");
            return roles.saveAndFlush(nuevoRol);
        });
        LocalDateTime aceptadoEn = LocalDateTime.now();
        Usuario usuario = new Usuario();
        usuario.setUsername(documento);
        usuario.setNumeroDocumento(documento);
        usuario.setTipoDocumento(request.getTipoDocumento());
        usuario.setNombres(request.getNombres().trim());
        usuario.setApellidos(request.getApellidos().trim());
        usuario.setFechaNacimiento(request.getFechaNacimiento());
        usuario.setCorreo(correo);
        usuario.setTelefono(request.getTelefono().trim());
        usuario.setPassword(passwordEncoder.encode(request.getPassword()));
        usuario.setEstado(true);
        usuario.setEliminado(false);
        usuario.setRol(rolPaciente);
        usuario.setFechaAceptacionTerminos(aceptadoEn);
        usuario.setFechaAutorizacionDatos(aceptadoEn);
        try {
            usuarios.saveAndFlush(usuario);
            if (dni) {
                pacientes.findByDni(documento).orElseGet(() -> {
                    Paciente paciente = new Paciente();
                    paciente.setDni(documento);
                    paciente.setNombres(usuario.getNombres());
                    paciente.setApellidos(usuario.getApellidos());
                    paciente.setFechaNacimiento(usuario.getFechaNacimiento());
                    paciente.setCorreo(usuario.getCorreo());
                    paciente.setTelefono(usuario.getTelefono());
                    return pacientes.save(paciente);
                });
            }
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "El número de documento o el correo electrónico ya está registrado");
        }
        return new RegisterResponse("Cuenta creada exitosamente", documento);
    }

    public RecoveryCodeResponse recuperarPorCorreo(RecoverEmailRequest request) {
        String identificador = normalizarIdentificador(request.getCorreo());
        asegurarCanalDisponible();
        limitarSolicitudes(identificador);
        Usuario usuario = usuarios.findByCorreoIgnoreCaseOrUsernameIgnoreCase(
                identificador, identificador).orElse(null);
        if (usuario == null || usuario.getCorreo() == null || usuario.getCorreo().isBlank()) {
            return respuestaRecuperacion(null);
        }
        return emitirCodigo(identificador, usuario);
    }

    public RecoveryCodeResponse recuperarPorDatos(RecoverDataRequest request) {
        String documento = normalizarDocumento(request.getNumeroDocumento());
        asegurarCanalDisponible();
        limitarSolicitudes(documento.toLowerCase(Locale.ROOT));
        Usuario usuario = usuarios.findByNumeroDocumentoAndFechaNacimiento(
                documento, request.getFechaNacimiento()).orElse(null);
        if (usuario == null || usuario.getCorreo() == null || usuario.getCorreo().isBlank()) {
            return respuestaRecuperacion(null);
        }
        return emitirCodigo(normalizarIdentificador(documento), usuario);
    }

    @Transactional
    public synchronized AuthMessageResponse restablecerPassword(ResetPasswordRequest request) {
        String clave = normalizarIdentificador(request.getIdentificador());
        RecoveryChallenge reto = recoveryCodes.get(clave);
        if (reto == null) {
            throw codigoInvalido();
        }
        if (!reto.expiraEn().isAfter(Instant.now())) {
            recoveryCodes.remove(clave, reto);
            throw codigoInvalido();
        }
        if (!coincide(reto, request.getCodigo())) {
            if (reto.intentos().incrementAndGet() >= MAX_CODE_ATTEMPTS) {
                recoveryCodes.remove(clave, reto);
            }
            throw codigoInvalido();
        }

        Usuario usuario = usuarios.findByUsername(reto.username())
                .orElseThrow(AuthService::codigoInvalido);
        usuario.setPassword(passwordEncoder.encode(request.getNuevaPassword()));
        usuarios.saveAndFlush(usuario);
        recoveryCodes.remove(clave, reto);
        return new AuthMessageResponse("Contraseña actualizada correctamente");
    }

    private void asegurarCanalDisponible() {
        if (!modoDebug() && !emailSender.disponible()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "El servicio de recuperación por correo no está configurado");
        }
    }

    private void limitarSolicitudes(String identificador) {
        Instant ahora = Instant.now();
        requestTimes.entrySet().removeIf(entry -> entry.getValue().plus(REQUEST_COOLDOWN).isBefore(ahora));
        recoveryCodes.entrySet().removeIf(entry -> !entry.getValue().expiraEn().isAfter(ahora));
        if (requestTimes.size() >= MAX_TRACKED_REQUESTS && !requestTimes.containsKey(identificador)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Espera un minuto antes de solicitar otro código");
        }
        if (recoveryCodes.size() >= MAX_TRACKED_REQUESTS && !recoveryCodes.containsKey(identificador)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "No se pueden procesar más solicitudes en este momento");
        }
        Instant anterior = requestTimes.putIfAbsent(identificador, ahora);
        if (anterior != null && anterior.plus(REQUEST_COOLDOWN).isAfter(ahora)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Espera un minuto antes de solicitar otro código");
        }
        if (anterior != null) {
            requestTimes.replace(identificador, anterior, ahora);
        }
    }

    private RecoveryCodeResponse emitirCodigo(String identificador, Usuario usuario) {
        String codigo = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        RecoveryChallenge reto = new RecoveryChallenge(
                usuario.getUsername(), salt, digest(salt, codigo),
                Instant.now().plus(CODE_LIFETIME), new AtomicInteger());
        if (modoDebug()) {
            log.info("CODIGO RECUPERACION PARA {}: {}", enmascararCorreo(usuario.getCorreo()), codigo);
        } else {
            try {
                emailSender.enviar(usuario.getCorreo(), codigo);
            } catch (MailException ex) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE, "No se pudo enviar el código. Inténtalo más tarde");
            }
        }
        recoveryCodes.put(identificador, reto);
        return respuestaRecuperacion(modoDebug() ? codigo : null);
    }

    private RecoveryCodeResponse respuestaRecuperacion(String debugCodigo) {
        return new RecoveryCodeResponse(RECOVERY_MESSAGE, debugCodigo);
    }

    private boolean modoDebug() {
        return debugCodeConfigured && environment.acceptsProfiles(Profiles.of("dev", "test"));
    }

    private boolean coincide(RecoveryChallenge reto, String codigo) {
        return MessageDigest.isEqual(reto.digest(), digest(reto.salt(), codigo));
    }

    private byte[] digest(byte[] salt, String codigo) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            return digest.digest(codigo.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no está disponible", ex);
        }
    }

    private String normalizarIdentificador(String identificador) {
        return identificador.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizarDocumento(String documento) {
        return documento.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    private String enmascararCorreo(String correo) {
        int separador = correo.indexOf('@');
        if (separador <= 0) return "cuenta";
        return correo.charAt(0) + "***" + correo.substring(separador);
    }

    private static ResponseStatusException codigoInvalido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código es inválido o expiró");
    }

    private record RecoveryChallenge(
            String username, byte[] salt, byte[] digest, Instant expiraEn, AtomicInteger intentos) {}
}
