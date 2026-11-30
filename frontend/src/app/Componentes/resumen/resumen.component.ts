import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, finalize } from 'rxjs';
import { AdminUsuarioService } from '../../Servicios/admin-usuario.service';
import { CitaService } from '../../Servicios/cita.service';
import { MedicoService } from '../../Servicios/medico.service';
import { PacienteService } from '../../Servicios/paciente.service';
import { EspecialidadService } from '../../Servicios/especialidad.service';
import { mensajeError } from '../../shared/form-utils';

@Component({
  selector: 'app-resumen',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './resumen.component.html',
  styleUrl: './resumen.component.scss',
})
export class ResumenComponent implements OnInit {
  conteos = { citas: 0, pendientes: 0, pacientes: 0, medicos: 0, especialidades: 0, usuarios: 0 };
  cargando = false;
  error = '';

  constructor(
    private citas: CitaService,
    private pacientes: PacienteService,
    private medicos: MedicoService,
    private especialidades: EspecialidadService,
    private usuarios: AdminUsuarioService,
  ) {}

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';
    forkJoin({
      citas: this.citas.listar(),
      pacientes: this.pacientes.listar(),
      medicos: this.medicos.listar(),
      especialidades: this.especialidades.listar(),
      usuarios: this.usuarios.listarActivos(),
    })
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (datos) => {
          this.conteos = {
            citas: datos.citas.length,
            pendientes: datos.citas.filter((cita) => cita.estado === 'PENDIENTE').length,
            pacientes: datos.pacientes.length,
            medicos: datos.medicos.length,
            especialidades: datos.especialidades.length,
            usuarios: datos.usuarios.length,
          };
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }
}
