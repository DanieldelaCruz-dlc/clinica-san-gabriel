import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { AuthService } from '../../Servicios/auth.service';
import { PortalPacienteService } from '../../Servicios/portal-paciente.service';
import {
  AtencionPaciente,
  CitaPaciente,
  EspecialidadPaciente,
  MedicoPaciente,
  PerfilPaciente,
  ReservarCitaPaciente,
} from '../../modelos/portal-paciente';
import { FeedbackComponent } from '../../shared/feedback.component';
import { FieldErrorComponent } from '../../shared/field-error.component';
import { mensajeError } from '../../shared/form-utils';

type PortalVista = 'inicio' | 'citas' | 'atenciones' | 'reservar' | 'perfil';
type FiltroCitas = 'proximas' | 'historial';

@Component({
  selector: 'app-portal-paciente',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, FeedbackComponent, FieldErrorComponent],
  templateUrl: './portal-paciente.component.html',
  styleUrl: './portal-paciente.component.scss',
})
export class PortalPacienteComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly portal = inject(PortalPacienteService);

  readonly perfilSesion = this.auth.perfil;
  readonly fechaMinima = this.mananaLocal();
  readonly horarios = ['08:00', '09:00', '10:00', '11:00', '14:00', '15:00', '16:00'];
  readonly pasos = ['Especialidad', 'Médico', 'Fecha y hora', 'Verificación'];
  readonly form = this.fb.nonNullable.group({
    idEspecialidad: [0, Validators.min(1)],
    idMedico: [0, Validators.min(1)],
    modalidad: ['Presencial' as 'Presencial' | 'Virtual', Validators.required],
    fechaCita: ['', Validators.required],
    horaCita: ['', Validators.required],
    motivoConsulta: ['', Validators.maxLength(255)],
    consentimientoAceptado: [false, Validators.requiredTrue],
  });

  vista: PortalVista = 'inicio';
  filtroCitas: FiltroCitas = 'proximas';
  paso = 1;
  perfilPaciente: PerfilPaciente | null = null;
  citas: CitaPaciente[] = [];
  atenciones: AtencionPaciente[] = [];
  especialidades: EspecialidadPaciente[] = [];
  medicos: MedicoPaciente[] = [];
  reservaExitosa: CitaPaciente | null = null;
  porCancelar: CitaPaciente | null = null;
  error = '';
  exito = '';
  cargando = false;
  guardando = false;
  mostrarConsentimiento = false;
  private cargasInicioPendientes = 0;

  constructor(route: ActivatedRoute) {
    route.data.subscribe((data) => {
      this.vista = data['portalVista'] as PortalVista;
      this.error = '';
      this.exito = '';
      this.reservaExitosa = null;
      this.paso = 1;
      this.cargarVista();
    });
  }

  get nombreCompleto(): string {
    const perfil = this.perfilPaciente;
    const nombre = `${perfil?.nombres ?? ''} ${perfil?.apellidos ?? ''}`.trim();
    if (nombre) return nombre;
    const sesion = this.auth.perfil();
    return (
      `${sesion?.nombres ?? ''} ${sesion?.apellidos ?? ''}`.trim() || sesion?.username || 'Paciente'
    );
  }

  get citasProgramadas(): CitaPaciente[] {
    const hoy = this.hoyLocal();
    return this.citas.filter(
      (cita) =>
        (cita.estado === 'PENDIENTE' || cita.estado === 'CONFIRMADA') && cita.fechaCita >= hoy,
    );
  }

  get citasFiltradas(): CitaPaciente[] {
    return this.filtroCitas === 'proximas'
      ? this.citasProgramadas
      : this.citas.filter((cita) => !this.citasProgramadas.includes(cita));
  }

  get especialidadSeleccionada(): EspecialidadPaciente | undefined {
    return this.especialidades.find(
      (especialidad) => especialidad.idEspecialidad === this.form.controls.idEspecialidad.value,
    );
  }

  get medicoSeleccionado(): MedicoPaciente | undefined {
    return this.medicos.find((medico) => medico.idMedico === this.form.controls.idMedico.value);
  }

  get puedeReservar(): boolean {
    const sesion = this.auth.perfil();
    const documento =
      this.perfilPaciente?.numeroDocumento ?? sesion?.numeroDocumento ?? sesion?.username;
    const tipo = this.perfilPaciente?.tipoDocumento ?? sesion?.tipoDocumento;
    return tipo === 'D.N.I.' && /^\d{8}$/.test(documento ?? '');
  }

  private cargarVista(): void {
    switch (this.vista) {
      case 'inicio':
        this.cargarInicio();
        break;
      case 'citas':
        this.cargarCitas();
        break;
      case 'atenciones':
        this.cargarAtenciones();
        break;
      case 'reservar':
        this.cargarPerfil();
        this.cargarEspecialidades();
        break;
      case 'perfil':
        this.cargarPerfil();
        break;
    }
  }

  private cargarInicio(): void {
    this.error = '';
    this.cargasInicioPendientes = 3;
    this.cargando = true;
    this.portal
      .perfil()
      .pipe(finalize(() => this.terminarCargaInicio()))
      .subscribe({
        next: (perfil) => (this.perfilPaciente = perfil),
        error: (error) => (this.error = mensajeError(error)),
      });
    this.portal
      .misCitas()
      .pipe(finalize(() => this.terminarCargaInicio()))
      .subscribe({
        next: (citas) => (this.citas = citas),
        error: (error) => (this.error = mensajeError(error)),
      });
    this.portal
      .misAtenciones()
      .pipe(finalize(() => this.terminarCargaInicio()))
      .subscribe({
        next: (atenciones) => (this.atenciones = atenciones),
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  private terminarCargaInicio(): void {
    this.cargasInicioPendientes -= 1;
    this.cargando = this.cargasInicioPendientes > 0;
  }

  cargarPerfil(): void {
    this.cargando = true;
    this.portal
      .perfil()
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (perfil) => (this.perfilPaciente = perfil),
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  cargarCitas(): void {
    this.cargando = true;
    this.error = '';
    this.portal
      .misCitas()
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (citas) => (this.citas = citas),
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  cargarAtenciones(): void {
    this.cargando = true;
    this.error = '';
    this.portal
      .misAtenciones()
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (atenciones) => (this.atenciones = atenciones),
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  cargarEspecialidades(): void {
    this.cargando = true;
    this.error = '';
    this.portal
      .especialidades()
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (especialidades) => (this.especialidades = especialidades),
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  seleccionarEspecialidad(id: number): void {
    this.form.controls.idEspecialidad.setValue(id);
    this.form.controls.idMedico.reset(0);
    this.medicos = [];
  }

  continuarEspecialidad(): void {
    const id = this.form.controls.idEspecialidad.value;
    if (!id) return;
    this.cargando = true;
    this.error = '';
    this.portal
      .medicos(id)
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (medicos) => {
          this.medicos = medicos;
          this.paso = 2;
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  seleccionarMedico(id: number): void {
    this.form.controls.idMedico.setValue(id);
    this.paso = 3;
  }

  continuarHorario(): void {
    this.form.controls.fechaCita.markAsTouched();
    this.form.controls.horaCita.markAsTouched();
    if (
      !this.form.controls.fechaCita.value ||
      !this.form.controls.horaCita.value ||
      !this.form.controls.idMedico.value
    ) {
      return;
    }
    this.paso = 4;
  }

  seleccionarHora(hora: string): void {
    this.form.controls.horaCita.setValue(hora);
  }

  abrirConsentimiento(): void {
    this.mostrarConsentimiento = true;
  }

  aceptarConsentimiento(): void {
    this.form.controls.consentimientoAceptado.setValue(true);
    this.mostrarConsentimiento = false;
  }

  reservar(): void {
    this.form.markAllAsTouched();
    if (!this.puedeReservar || this.form.invalid || this.guardando) return;
    const datos = this.form.getRawValue();
    if (!datos.idEspecialidad || !datos.idMedico) return;

    const reserva: ReservarCitaPaciente = {
      idEspecialidad: datos.idEspecialidad,
      idMedico: datos.idMedico,
      fechaCita: datos.fechaCita,
      horaCita: `${datos.horaCita}:00`,
      modalidad: datos.modalidad,
      motivoConsulta: datos.motivoConsulta.trim() || null,
      consentimientoAceptado: true,
    };

    this.guardando = true;
    this.error = '';
    this.portal
      .reservar(reserva)
      .pipe(finalize(() => (this.guardando = false)))
      .subscribe({
        next: (cita) => {
          this.reservaExitosa = cita;
          this.exito = 'Tu cita fue reservada correctamente.';
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  confirmarCancelacion(): void {
    const cita = this.porCancelar;
    if (!cita || this.guardando) return;
    this.guardando = true;
    this.error = '';
    this.exito = '';
    this.portal
      .cancelar(cita.idCita)
      .pipe(
        finalize(() => {
          this.guardando = false;
          this.porCancelar = null;
        }),
      )
      .subscribe({
        next: () => {
          this.exito = 'La cita fue cancelada.';
          this.cargarCitas();
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  esCancelable(cita: CitaPaciente): boolean {
    return cita.estado === 'PENDIENTE' || cita.estado === 'CONFIRMADA';
  }

  volverAlPasoAnterior(): void {
    if (this.paso > 1) this.paso -= 1;
  }

  private hoyLocal(): string {
    const ahora = new Date();
    return this.fechaComoCadena(ahora);
  }

  private mananaLocal(): string {
    const manana = new Date();
    manana.setDate(manana.getDate() + 1);
    return this.fechaComoCadena(manana);
  }

  private fechaComoCadena(fecha: Date): string {
    const año = fecha.getFullYear();
    const mes = String(fecha.getMonth() + 1).padStart(2, '0');
    const dia = String(fecha.getDate()).padStart(2, '0');
    return `${año}-${mes}-${dia}`;
  }
}
