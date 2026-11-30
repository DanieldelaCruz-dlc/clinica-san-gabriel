import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, RouterLink, RouterLinkActive } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { AuthService } from '../../Servicios/auth.service';
import { PortalPacienteService } from '../../Servicios/portal-paciente.service';
import { CitaPaciente, EspecialidadPaciente, MedicoPaciente } from '../../modelos/portal-paciente';
import { FeedbackComponent } from '../../shared/feedback.component';
import { FieldErrorComponent } from '../../shared/field-error.component';
import { hoyLocal, mensajeError } from '../../shared/form-utils';

type PortalVista = 'citas' | 'reservar' | 'perfil';

@Component({
  selector: 'app-portal-paciente',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    RouterLinkActive,
    FeedbackComponent,
    FieldErrorComponent,
  ],
  templateUrl: './portal-paciente.component.html',
  styleUrl: './portal-paciente.component.scss',
})
export class PortalPacienteComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  readonly vista: PortalVista;
  readonly hoy = hoyLocal();
  readonly perfil = this.auth.perfil;
  readonly form = this.fb.nonNullable.group({
    idEspecialidad: [0, Validators.min(1)],
    idMedico: [0, Validators.min(1)],
    fechaCita: ['', Validators.required],
    horaCita: ['', Validators.required],
    motivoConsulta: ['', Validators.maxLength(255)],
  });
  citas: CitaPaciente[] = [];
  especialidades: EspecialidadPaciente[] = [];
  medicos: MedicoPaciente[] = [];
  error = '';
  exito = '';
  cargando = false;
  guardando = false;
  porCancelar: CitaPaciente | null = null;

  constructor(
    private portal: PortalPacienteService,
    route: ActivatedRoute,
  ) {
    this.vista = route.snapshot.data['portalVista'] as PortalVista;
  }

  ngOnInit(): void {
    if (this.vista === 'reservar') this.cargarEspecialidades();
    else if (this.vista === 'citas') this.cargarCitas();
  }

  get nombreCompleto(): string {
    const perfil = this.auth.perfil();
    return `${perfil?.nombres ?? ''} ${perfil?.apellidos ?? ''}`.trim() || perfil?.username || 'Paciente';
  }

  get puedeReservar(): boolean {
    const perfil = this.auth.perfil();
    return perfil?.tipoDocumento === 'D.N.I.' && /^\d{8}$/.test(perfil.numeroDocumento ?? perfil.username);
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

  cambiarEspecialidad(): void {
    this.form.controls.idMedico.setValue(0);
    this.medicos = [];
    const id = this.form.controls.idEspecialidad.value;
    if (!id) return;
    this.cargando = true;
    this.portal
      .medicos(id)
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (medicos) => (this.medicos = medicos),
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  reservar(): void {
    this.form.markAllAsTouched();
    if (!this.puedeReservar || this.form.invalid || this.guardando) return;
    const datos = this.form.getRawValue();
    if (new Date(`${datos.fechaCita}T${datos.horaCita}`).getTime() <= Date.now()) {
      this.error = 'Selecciona una fecha y hora futuras.';
      return;
    }
    this.guardando = true;
    this.error = '';
    this.exito = '';
    this.portal
      .reservar({
        idMedico: datos.idMedico,
        fechaCita: datos.fechaCita,
        horaCita: datos.horaCita.length === 5 ? `${datos.horaCita}:00` : datos.horaCita,
        motivoConsulta: datos.motivoConsulta.trim() || null,
      })
      .pipe(finalize(() => (this.guardando = false)))
      .subscribe({
        next: (cita) => {
          this.exito = `Tu cita para el ${cita.fechaCita} a las ${cita.horaCita.slice(0, 5)} fue reservada.`;
          this.form.reset({
            idEspecialidad: 0,
            idMedico: 0,
            fechaCita: '',
            horaCita: '',
            motivoConsulta: '',
          });
          this.medicos = [];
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
}
