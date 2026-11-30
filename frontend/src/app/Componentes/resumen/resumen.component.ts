import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, finalize } from 'rxjs';
import { AdminUsuarioService } from '../../Servicios/admin-usuario.service';
import { CitaService } from '../../Servicios/cita.service';
import { MedicoService } from '../../Servicios/medico.service';
import { PacienteService } from '../../Servicios/paciente.service';
import { CitaResponse } from '../../modelos/cita';
import { Medico } from '../../modelos/medico';
import { Paciente } from '../../modelos/paciente';
import { mensajeError, hoyLocal } from '../../shared/form-utils';

@Component({
  selector: 'app-resumen',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './resumen.component.html',
  styleUrl: './resumen.component.scss',
})
export class ResumenComponent implements OnInit {
  readonly hoy = hoyLocal();
  conteos = { citasHoy: 0, pendientesHoy: 0, pacientes: 0, medicosActivos: 0, usuarios: 0 };
  citasHoy: CitaResponse[] = [];
  pacientes: Paciente[] = [];
  medicos: Medico[] = [];
  cargando = false;
  error = '';

  constructor(
    private citasService: CitaService,
    private pacientesService: PacienteService,
    private medicosService: MedicoService,
    private usuariosService: AdminUsuarioService,
  ) {}

  ngOnInit(): void {
    this.cargar();
  }

  get proximasCitas(): CitaResponse[] {
    const ahora = new Date();
    const horaActual = `${String(ahora.getHours()).padStart(2, '0')}:${String(ahora.getMinutes()).padStart(2, '0')}`;
    return this.citasHoy
      .filter(
        (cita) =>
          cita.horaCita.slice(0, 5) >= horaActual &&
          (cita.estado === 'PENDIENTE' || cita.estado === 'CONFIRMADA'),
      )
      .sort((a, b) => a.horaCita.localeCompare(b.horaCita));
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';
    forkJoin({
      citas: this.citasService.listar(this.hoy),
      pacientes: this.pacientesService.listar(),
      medicos: this.medicosService.listar(),
      usuarios: this.usuariosService.listarActivos(),
    })
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (datos) => {
          this.citasHoy = datos.citas;
          this.pacientes = datos.pacientes;
          this.medicos = datos.medicos;
          this.conteos = {
            citasHoy: datos.citas.length,
            pendientesHoy: datos.citas.filter((cita) => cita.estado === 'PENDIENTE').length,
            pacientes: datos.pacientes.length,
            medicosActivos: datos.medicos.filter((medico) => medico.estado).length,
            usuarios: datos.usuarios.length,
          };
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  nombrePaciente(id: number): string {
    const paciente = this.pacientes.find((dato) => dato.idPaciente === id);
    return paciente ? `${paciente.nombres} ${paciente.apellidos}` : `Paciente #${id}`;
  }

  dniPaciente(id: number): string {
    return this.pacientes.find((dato) => dato.idPaciente === id)?.dni ?? 'Documento no disponible';
  }

  nombreMedico(id: number): string {
    const medico = this.medicos.find((dato) => dato.idMedico === id);
    return medico ? `Dr(a). ${medico.nombres} ${medico.apellidos}` : `Médico #${id}`;
  }
}
