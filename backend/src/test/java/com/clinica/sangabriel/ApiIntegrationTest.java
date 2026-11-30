package com.clinica.sangabriel;

import com.clinica.sangabriel.model.*;
import com.clinica.sangabriel.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.Map;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder passwords;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;
    @Autowired PacienteRepository pacientes;
    @Autowired MedicoRepository medicos;
    @Autowired EspecialidadRepository especialidades;
    @Autowired CitaRepository citas;
    @Autowired AtencionRepository atenciones;
    String admin, recepcion, medico;

    @BeforeEach
    void preparar() throws Exception {
        atenciones.deleteAll(); citas.deleteAll(); medicos.deleteAll(); pacientes.deleteAll();
        especialidades.deleteAll(); usuarios.deleteAll(); roles.deleteAll();
        for (String nombre : new String[]{"ADMIN", "RECEPCION", "MEDICO"}) {
            Rol rol = roles.save(new Rol(null, nombre));
            usuarios.save(new Usuario(null, nombre.toLowerCase(), passwords.encode("PruebaClinica123!"), true, rol));
        }
        admin = login("admin"); recepcion = login("recepcion"); medico = login("medico");
    }

    String login(String usuario) throws Exception {
        return respuesta(post("/api/auth/login"), null, Map.of("username", usuario, "password", "PruebaClinica123!"), 200).get("token").asText();
    }
    JsonNode respuesta(MockHttpServletRequestBuilder request, String token, Object datos, int status) throws Exception {
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (datos != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(datos));
        String body = mvc.perform(request).andExpect(status().is(status)).andReturn().getResponse().getContentAsString();
        return body.isBlank() ? json.nullNode() : json.readTree(body);
    }
    JsonNode especialidad() throws Exception {
        return respuesta(post("/api/especialidades"), admin, Map.of("nombre", "General prueba", "descripcion", "Prueba", "estado", true), 201);
    }
    Map<String, Object> datosPaciente(String dni) {
        return Map.of("dni", dni, "nombres", "Paciente", "apellidos", "Prueba", "fechaNacimiento", "2000-01-01", "sexo", "F", "correo", "paciente@example.test");
    }
    Map<String, Object> datosRegistro(String documento, String correo) {
        return Map.of(
            "tipoDocumento", "D.N.I.", "numeroDocumento", documento,
            "nombres", "Paciente Demo", "apellidos", "Prueba Clínica",
            "fechaNacimiento", "1998-04-12", "correo", correo,
            "telefono", "987654321", "password", "Paciente123!",
            "terminos", true, "datosPersonales", true);
    }
    JsonNode paciente() throws Exception { return respuesta(post("/api/pacientes"), recepcion, datosPaciente("90000001"), 201); }
    Map<String, Object> datosMedico(int idEspecialidad) {
        return Map.of("dni", "90000002", "nombres", "Medico", "apellidos", "Prueba", "cmp", "TEST001", "estado", true, "especialidad", Map.of("idEspecialidad", idEspecialidad));
    }
    JsonNode profesional(int idEspecialidad) throws Exception { return respuesta(post("/api/medicos"), admin, datosMedico(idEspecialidad), 201); }
    Map<String, Object> datosCita(int idPaciente, int idMedico) {
        return Map.of("idPaciente", idPaciente, "idMedico", idMedico, "fechaCita", LocalDate.now().plusDays(1).toString(), "horaCita", "10:30:00", "motivoConsulta", "Prueba de integración");
    }

    @Test
    void corsLoginYPermisosSeAplicanEnElServidor() throws Exception {
        mvc.perform(options("/api/pacientes").header("Origin", "http://localhost:4200")
            .header("Access-Control-Request-Method", "POST").header("Access-Control-Request-Headers", "authorization,content-type"))
            .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mvc.perform(options("/api/pacientes").header("Origin", "http://ejemplo.invalid")
            .header("Access-Control-Request-Method", "POST")).andExpect(status().isForbidden());
        mvc.perform(get("/api/pacientes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/pacientes").header("Authorization", "Bearer token-invalido")).andExpect(status().isUnauthorized());
        respuesta(post("/api/auth/login"), null, Map.of("username", "admin", "password", "incorrecta"), 401);
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + admin))
            .andExpect(jsonPath("$.rol").value("ADMIN")).andExpect(jsonPath("$.password").doesNotExist());
        respuesta(get("/api/medicos"), recepcion, null, 200);
        respuesta(post("/api/medicos"), recepcion, datosMedico(1), 403);
        respuesta(get("/api/atenciones"), recepcion, null, 403);
        respuesta(post("/api/pacientes"), medico, datosPaciente("90000004"), 403);
    }

    @Test
    void crudDeTablasBasicasValidaDuplicadosYEliminaSoloSinRelaciones() throws Exception {
        int e = especialidad().get("idEspecialidad").asInt();
        int m = profesional(e).get("idMedico").asInt();
        int p = paciente().get("idPaciente").asInt();
        respuesta(post("/api/pacientes"), recepcion, datosPaciente("90000001"), 409);
        respuesta(post("/api/pacientes"), recepcion, datosPaciente("123"), 400);
        respuesta(post("/api/medicos"), admin, datosMedico(e), 409);
        respuesta(put("/api/medicos/" + m), admin, datosMedico(e), 200);
        respuesta(put("/api/pacientes/" + p), recepcion, datosPaciente("90000003"), 200);
        respuesta(put("/api/especialidades/" + e), admin, Map.of("nombre", "Actualizada", "estado", true), 200);
        assertThat(respuesta(get("/api/pacientes?dni=90000003"), recepcion, null, 200).size()).isEqualTo(1);
        assertThat(respuesta(get("/api/medicos?idEspecialidad=" + e), recepcion, null, 200).size()).isEqualTo(1);
        respuesta(delete("/api/especialidades/" + e), admin, null, 409);
        respuesta(delete("/api/medicos/" + m), admin, null, 204);
        respuesta(delete("/api/especialidades/" + e), admin, null, 204);
        respuesta(delete("/api/pacientes/" + p), recepcion, null, 204);
        assertThat(pacientes.count()).isZero(); assertThat(medicos.count()).isZero();
    }

    @Test
    void citaAtencionYPersistenciaMantienenLaIntegridad() throws Exception {
        int e = especialidad().get("idEspecialidad").asInt();
        int m = profesional(e).get("idMedico").asInt();
        int p = paciente().get("idPaciente").asInt();
        JsonNode c = respuesta(post("/api/citas"), recepcion, datosCita(p,m), 201);
        int id = c.get("idCita").asInt();
        assertThat(c.get("idPaciente").asInt()).isEqualTo(p);
        assertThat(c.has("paciente")).isFalse(); // El DTO de citas es plano.
        respuesta(post("/api/citas"), recepcion, datosCita(p,m), 409);
        respuesta(put("/api/citas/" + id), recepcion, datosCita(p,m), 200);
        respuesta(patch("/api/citas/" + id + "/estado?nuevoEstado=CONFIRMADA"), recepcion, null, 200);
        respuesta(patch("/api/citas/" + id + "/estado?nuevoEstado=ATENDIDA"), recepcion, null, 400);
        respuesta(delete("/api/pacientes/" + p), recepcion, null, 409);
        respuesta(delete("/api/medicos/" + m), admin, null, 409);
        Map<String, Object> invalida = Map.of("cita", Map.of("idCita", id), "diagnostico", "  ");
        respuesta(post("/api/atenciones"), medico, invalida, 400);
        assertThat(citas.findById(id).orElseThrow().getEstado()).isEqualTo(Cita.EstadoCita.CONFIRMADA);
        Map<String, Object> atencion = Map.of("cita", Map.of("idCita", id), "diagnostico", "Prueba académica", "observaciones", "Datos ficticios");
        JsonNode a = respuesta(post("/api/atenciones"), medico, atencion, 201);
        assertThat(a.get("cita").get("paciente").get("idPaciente").asInt()).isEqualTo(p);
        assertThat(citas.findById(id).orElseThrow().getEstado()).isEqualTo(Cita.EstadoCita.ATENDIDA);
        respuesta(post("/api/atenciones"), medico, atencion, 409);
        respuesta(put("/api/atenciones/" + a.get("idAtencion").asInt()), medico, atencion, 200);
        respuesta(patch("/api/citas/" + id + "/estado?nuevoEstado=CANCELADA"), recepcion, null, 409);
        assertThat(atenciones.count()).isEqualTo(1);
    }

    @Test
    void cancelarLiberaElTurnoYBloqueaLaAtencion() throws Exception {
        int e = especialidad().get("idEspecialidad").asInt(); int m = profesional(e).get("idMedico").asInt(); int p = paciente().get("idPaciente").asInt();
        int id = respuesta(post("/api/citas"), recepcion, datosCita(p,m), 201).get("idCita").asInt();
        respuesta(patch("/api/citas/" + id + "/estado?nuevoEstado=CANCELADA"), recepcion, null, 200);
        respuesta(post("/api/atenciones"), medico, Map.of("cita", Map.of("idCita", id), "diagnostico", "Prueba"), 409);
        respuesta(post("/api/citas"), recepcion, datosCita(p,m), 201);
        assertThat(citas.count()).isEqualTo(2);
        assertThat(atenciones.count()).isZero();
    }

    @Test
    void dosReservasSimultaneasSoloOcupanElTurnoUnaVez() throws Exception {
        int e = especialidad().get("idEspecialidad").asInt();
        int m = profesional(e).get("idMedico").asInt();
        int p = paciente().get("idPaciente").asInt();
        String body = json.writeValueAsString(datosCita(p, m));
        var inicio = new CountDownLatch(1);
        var ejecutor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Integer> reservar = () -> {
                inicio.await(5, TimeUnit.SECONDS);
                return mvc.perform(post("/api/citas").header("Authorization", "Bearer " + recepcion)
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getStatus();
            };
            var primera = ejecutor.submit(reservar);
            var segunda = ejecutor.submit(reservar);
            inicio.countDown();
            assertThat(List.of(primera.get(10, TimeUnit.SECONDS), segunda.get(10, TimeUnit.SECONDS)))
                .containsExactlyInAnyOrder(201, 409);
            assertThat(citas.count()).isEqualTo(1);
        } finally {
            ejecutor.shutdownNow();
        }
    }

    @Test
    void registroPublicoCreaUnaCuentaPacienteYProtegeLosConsentimientos() throws Exception {
        Map<String, Object> datos = datosRegistro("90123456", "nuevo.paciente@example.test");
        JsonNode creada = respuesta(post("/api/auth/register"), null, datos, 201);

        assertThat(creada.get("mensaje").asText()).isEqualTo("Cuenta creada exitosamente");
        assertThat(creada.get("username").asText()).isEqualTo("90123456");
        Usuario usuario = usuarios.findByUsername("90123456").orElseThrow();
        assertThat(usuario.getEstado()).isTrue();
        assertThat(usuario.getEliminado()).isFalse();
        assertThat(usuario.getRol().getNombre()).isEqualTo("PACIENTE");
        assertThat(usuario.getFechaAceptacionTerminos()).isNotNull();
        assertThat(usuario.getFechaAutorizacionDatos()).isNotNull();
        assertThat(passwords.matches("Paciente123!", usuario.getPassword())).isTrue();

        respuesta(post("/api/auth/register"), null, datosRegistro("90123456", "otro@example.test"), 409);
        respuesta(post("/api/auth/register"), null, datosRegistro("90123457", "NUEVO.PACIENTE@example.test"), 409);
        Map<String, Object> sinConsentimientos = new java.util.HashMap<>(datosRegistro("90123458", "sin.consentimiento@example.test"));
        sinConsentimientos.put("terminos", false);
        respuesta(post("/api/auth/register"), null, sinConsentimientos, 400);
        assertThat(usuarios.existsByUsername("90123458")).isFalse();
    }

    @Test
    void recuperacionPorCorreoEmiteCodigoTemporalYLoConsumeAlCambiarClave() throws Exception {
        String correo = "recuperacion.email@example.test";
        respuesta(post("/api/auth/register"), null, datosRegistro("90234567", correo), 201);
        JsonNode recuperacion = respuesta(
            post("/api/auth/recover/email"), null, Map.of("correo", correo.toUpperCase()), 200);
        String codigo = recuperacion.get("debugCodigo").asText();
        assertThat(codigo).matches("[0-9]{6}");

        Map<String, Object> cambio = Map.of(
            "identificador", correo, "codigo", codigo, "nuevaPassword", "NuevaClave123!");
        assertThat(respuesta(post("/api/auth/recover/reset-password"), null, cambio, 200)
            .get("mensaje").asText()).isEqualTo("Contraseña actualizada correctamente");
        respuesta(post("/api/auth/login"), null,
            Map.of("username", "90234567", "password", "NuevaClave123!"), 200);
        respuesta(post("/api/auth/recover/reset-password"), null, cambio, 400);
    }

    @Test
    void recuperacionPorDatosNoRevelaSiLaCuentaExisteYPermiteRestablecerla() throws Exception {
        respuesta(post("/api/auth/register"), null,
            datosRegistro("90345678", "recuperacion.datos@example.test"), 201);
        JsonNode desconocida = respuesta(
            post("/api/auth/recover/verify-data"), null,
            Map.of("numeroDocumento", "90345679", "fechaNacimiento", "1998-04-12"), 200);
        assertThat(desconocida.has("debugCodigo")).isFalse();

        JsonNode recuperacion = respuesta(
            post("/api/auth/recover/verify-data"), null,
            Map.of("numeroDocumento", "90345678", "fechaNacimiento", "1998-04-12"), 200);
        String codigo = recuperacion.get("debugCodigo").asText();
        respuesta(post("/api/auth/recover/reset-password"), null, Map.of(
            "identificador", "90345678", "codigo", codigo, "nuevaPassword", "DatosClave123!"), 200);
        respuesta(post("/api/auth/login"), null,
            Map.of("username", "90345678", "password", "DatosClave123!"), 200);
    }

    @Test
    void administracionDeUsuariosProtegeCredencialesYGestionaLaPapelera() throws Exception {
        JsonNode creada = respuesta(
            post("/api/auth/register"), null,
            datosRegistro("90456789", "admin.usuarios@example.test"), 201);
        Usuario usuario = usuarios.findByUsername(creada.get("username").asText()).orElseThrow();
        long id = usuario.getId();
        String tokenUsuario = login("90456789");

        respuesta(get("/api/admin/usuarios"), recepcion, null, 403);
        JsonNode activos = respuesta(get("/api/admin/usuarios"), admin, null, 200);
        assertThat(activos.toString()).doesNotContain("password");
        assertThat(activos.findValuesAsText("username")).contains("90456789");

        respuesta(patch("/api/admin/usuarios/" + usuarios.findByUsername("admin").orElseThrow().getId() + "/estado"),
            admin, Map.of("estado", false), 400);
        respuesta(patch("/api/admin/usuarios/" + usuarios.findByUsername("admin").orElseThrow().getId() + "/rol"),
            admin, Map.of("rol", "MEDICO"), 400);
        respuesta(delete("/api/admin/usuarios/" + usuarios.findByUsername("admin").orElseThrow().getId()),
            admin, null, 400);

        JsonNode desactivado = respuesta(
            patch("/api/admin/usuarios/" + id + "/estado"), admin, Map.of("estado", false), 200);
        assertThat(desactivado.get("estado").asBoolean()).isFalse();
        respuesta(post("/api/auth/login"), null,
            Map.of("username", "90456789", "password", "Paciente123!"), 401);
        respuesta(get("/api/usuarios/me"), tokenUsuario, null, 401);

        JsonNode actualizado = respuesta(
            patch("/api/admin/usuarios/" + id + "/rol"), admin, Map.of("rol", "MEDICO"), 200);
        assertThat(actualizado.get("rol").asText()).isEqualTo("MEDICO");
        respuesta(delete("/api/admin/usuarios/" + id), admin, null, 200);
        respuesta(post("/api/auth/register"), null,
            datosRegistro("90456789", "admin.usuarios@example.test"), 409);

        JsonNode papelera = respuesta(get("/api/admin/usuarios/papelera"), admin, null, 200);
        assertThat(papelera.findValuesAsText("username")).contains("90456789");
        assertThat(papelera.findValues("fechaEliminacion")).isNotEmpty();
        assertThat(respuesta(get("/api/admin/usuarios"), admin, null, 200)
            .findValuesAsText("username")).doesNotContain("90456789");

        respuesta(patch("/api/admin/usuarios/" + id + "/restaurar"), admin, null, 200);
        Usuario restaurado = usuarios.findById(id).orElseThrow();
        assertThat(restaurado.getEliminado()).isFalse();
        assertThat(restaurado.getEstado()).isTrue();
        assertThat(restaurado.getFechaEliminacion()).isNull();
        respuesta(delete("/api/admin/usuarios/" + id + "/definitivo"), admin, null, 400);

        respuesta(delete("/api/admin/usuarios/" + id), admin, null, 200);
        respuesta(delete("/api/admin/usuarios/" + id + "/definitivo"), admin, null, 200);
        assertThat(usuarios.existsById(id)).isFalse();
    }

    @Test
    void portalPacienteSoloPermiteConsultarYCancelarSusPropiasCitas() throws Exception {
        int idEspecialidad = especialidad().get("idEspecialidad").asInt();
        int idMedico = profesional(idEspecialidad).get("idMedico").asInt();
        respuesta(post("/api/auth/register"), null,
            datosRegistro("90567890", "portal.paciente@example.test"), 201);
        respuesta(post("/api/auth/register"), null,
            datosRegistro("90567891", "otro.portal@example.test"), 201);
        String tokenPaciente = login("90567890");
        String tokenOtroPaciente = login("90567891");

        assertThat(respuesta(get("/api/paciente/especialidades"), tokenPaciente, null, 200)
            .findValuesAsText("nombre")).contains("General prueba");
        assertThat(respuesta(get("/api/paciente/medicos?idEspecialidad=" + idEspecialidad),
            tokenPaciente, null, 200).findValuesAsText("cmp")).contains("TEST001");
        respuesta(get("/api/citas"), tokenPaciente, null, 403);

        JsonNode creada = respuesta(post("/api/paciente/reservar"), tokenPaciente, Map.of(
            "idMedico", idMedico,
            "fechaCita", LocalDate.now().plusDays(2).toString(),
            "horaCita", "10:00:00",
            "motivoConsulta", "Consulta de control"), 201);
        Integer idCita = creada.get("idCita").asInt();
        Integer idPaciente = pacientes.findByDni("90567890").orElseThrow().getIdPaciente();
        assertThat(creada.get("idPaciente").asInt()).isEqualTo(idPaciente);

        JsonNode misCitas = respuesta(get("/api/paciente/mis-citas"), tokenPaciente, null, 200);
        assertThat(misCitas.size()).isEqualTo(1);
        assertThat(misCitas.get(0).get("medico").asText()).contains("Medico Prueba");
        respuesta(patch("/api/paciente/mis-citas/" + idCita + "/cancelar"),
            tokenOtroPaciente, null, 404);
        JsonNode cancelada = respuesta(patch("/api/paciente/mis-citas/" + idCita + "/cancelar"),
            tokenPaciente, null, 200);
        assertThat(cancelada.get("estado").asText()).isEqualTo("CANCELADA");
        respuesta(patch("/api/paciente/mis-citas/" + idCita + "/cancelar"),
            tokenPaciente, null, 409);
    }

    @Test
    void portalPacienteDevuelvePerfilReservaConConsentimientoYExponeSuHistorial() throws Exception {
        int idEspecialidad = especialidad().get("idEspecialidad").asInt();
        int idMedico = profesional(idEspecialidad).get("idMedico").asInt();
        respuesta(post("/api/auth/register"), null,
            datosRegistro("90678901", "portal.detalle@example.test"), 201);
        String tokenPaciente = login("90678901");

        JsonNode perfil = respuesta(get("/api/portal-paciente/perfil"), tokenPaciente, null, 200);
        assertThat(perfil.get("numeroDocumento").asText()).isEqualTo("90678901");
        assertThat(perfil.get("nombres").asText()).isEqualTo("Paciente Demo");
        assertThat(perfil.get("sede").asText()).isEqualTo("Sede Principal - Lima Norte");
        assertThat(respuesta(get("/api/portal-paciente/medicos?especialidadId=" + idEspecialidad),
            tokenPaciente, null, 200).get(0).get("modalidadesDisponibles").size()).isEqualTo(2);
        respuesta(get("/api/portal-paciente/especialidades"), recepcion, null, 403);
        respuesta(get("/api/portal-paciente/especialidades"), admin, null, 200);

        String fechaPrimera = LocalDate.now().plusDays(2).toString();
        Map<String, Object> primeraReserva = Map.of(
            "idEspecialidad", idEspecialidad,
            "idMedico", idMedico,
            "fechaCita", fechaPrimera,
            "horaCita", "09:30:00",
            "modalidad", "Virtual",
            "motivoConsulta", "Consulta inicial",
            "consentimientoAceptado", true);
        Map<String, Object> sinConsentimiento = new java.util.HashMap<>(primeraReserva);
        sinConsentimiento.put("consentimientoAceptado", false);
        respuesta(post("/api/portal-paciente/citas"), tokenPaciente, sinConsentimiento, 400);

        JsonNode creada = respuesta(post("/api/portal-paciente/citas"), tokenPaciente, primeraReserva, 201);
        assertThat(creada.get("estado").asText()).isEqualTo("PENDIENTE");
        assertThat(creada.get("modalidad").asText()).isEqualTo("Virtual");
        JsonNode duplicada = respuesta(post("/api/portal-paciente/citas"), tokenPaciente, primeraReserva, 409);
        assertThat(duplicada.get("message").asText()).isEqualTo("El horario seleccionado ya no está disponible");

        int idCita = creada.get("idCita").asInt();
        respuesta(patch("/api/citas/" + idCita + "/estado?nuevoEstado=CONFIRMADA"), recepcion, null, 200);
        JsonNode cancelada = respuesta(
            patch("/api/portal-paciente/citas/" + idCita + "/cancelar"), tokenPaciente, null, 200);
        assertThat(cancelada.get("estado").asText()).isEqualTo("CANCELADA");

        Map<String, Object> reservaParaAtencion = Map.of(
            "idEspecialidad", idEspecialidad,
            "idMedico", idMedico,
            "fechaCita", LocalDate.now().plusDays(3).toString(),
            "horaCita", "10:30:00",
            "modalidad", "Presencial",
            "motivoConsulta", "Control",
            "consentimientoAceptado", true);
        int idCitaAtendida = respuesta(
            post("/api/portal-paciente/citas"), tokenPaciente, reservaParaAtencion, 201)
            .get("idCita").asInt();
        respuesta(post("/api/atenciones"), medico, Map.of(
            "cita", Map.of("idCita", idCitaAtendida),
            "signosVitales", "Presión normal",
            "diagnostico", "Control preventivo",
            "tratamientoReceta", "Hidratación",
            "observaciones", "Seguimiento en 30 días"), 201);

        JsonNode misCitas = respuesta(get("/api/portal-paciente/mis-citas"), tokenPaciente, null, 200);
        assertThat(misCitas.size()).isEqualTo(2);
        assertThat(misCitas.get(0).has("cmpMedico")).isTrue();
        JsonNode atencionesPaciente = respuesta(
            get("/api/portal-paciente/mis-atenciones"), tokenPaciente, null, 200);
        assertThat(atencionesPaciente.size()).isEqualTo(1);
        assertThat(atencionesPaciente.get(0).get("diagnostico").asText()).isEqualTo("Control preventivo");
        assertThat(atencionesPaciente.get(0).get("tratamientoReceta").asText()).isEqualTo("Hidratación");
    }
}
