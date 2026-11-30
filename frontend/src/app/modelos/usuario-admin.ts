import { Rol } from './auth';

export interface UsuarioAdmin {
  id: number;
  username: string;
  nombres: string | null;
  apellidos: string | null;
  tipoDocumento: string | null;
  numeroDocumento: string | null;
  correo: string | null;
  telefono: string | null;
  rol: Rol;
  estado: boolean | null;
  fechaEliminacion: string | null;
}

export type FiltroRol = Rol | 'TODOS';
