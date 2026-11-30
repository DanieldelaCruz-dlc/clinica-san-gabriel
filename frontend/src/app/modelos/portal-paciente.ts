import { EstadoCita } from './cita';

export interface PerfilPaciente {
  nombres: string;
  apellidos: string;
  tipoDocumento: string;
  numeroDocumento: string;
  fechaNacimiento: string | null;
  correo: string | null;
  telefono: string | null;
  direccion: string | null;
  sede: string;
  vigencia: string;
}

export interface CitaPaciente {
  idCita: number;
  fechaCita: string;
  horaCita: string;
  motivoConsulta: string | null;
  estado: EstadoCita;
  modalidad: 'Presencial' | 'Virtual' | string;
  nombreMedico: string;
  cmpMedico: string;
  nombreEspecialidad: string;
}

export interface AtencionPaciente {
  idAtencion: number;
  fechaAtencion: string | null;
  especialidad: string;
  medicoTratante: string;
  cmpMedico: string;
  signosVitales: string | null;
  diagnostico: string;
  tratamientoReceta: string | null;
  observaciones: string | null;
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
  nombreCompleto: string;
  cmp: string;
  especialidad: string;
  horarioSugerido: string;
  modalidadesDisponibles: string[];
}

export interface ReservarCitaPaciente {
  idEspecialidad: number;
  idMedico: number;
  fechaCita: string;
  horaCita: string;
  modalidad: 'Presencial' | 'Virtual';
  motivoConsulta: string | null;
  consentimientoAceptado: true;
}
