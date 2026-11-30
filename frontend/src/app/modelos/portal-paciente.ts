import { EstadoCita } from './cita';

export interface CitaPaciente {
  idCita: number;
  fechaCita: string;
  horaCita: string;
  especialidad: string;
  medico: string;
  motivoConsulta: string | null;
  estado: EstadoCita;
}

export interface EspecialidadPaciente {
  idEspecialidad: number;
  nombre: string;
  descripcion: string | null;
}

export interface MedicoPaciente {
  idMedico: number;
  nombres: string;
  apellidos: string;
  cmp: string;
}

export interface ReservarCitaPaciente {
  idMedico: number;
  fechaCita: string;
  horaCita: string;
  motivoConsulta: string | null;
}
