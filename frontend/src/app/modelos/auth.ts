export type Rol = 'ADMIN' | 'RECEPCION' | 'MEDICO' | 'PACIENTE';
export interface LoginRequest {
  username: string;
  password: string;
}
export interface RegisterRequest {
  tipoDocumento: string;
  numeroDocumento: string;
  nombres: string;
  apellidos: string;
  fechaNacimiento: string;
  correo: string;
  telefono: string;
  password: string;
  terminos: boolean;
  datosPersonales: boolean;
}
export interface RegisterResponse {
  mensaje: string;
  username: string;
}
export interface RecoveryCodeResponse {
  mensaje: string;
  debugCodigo?: string;
}
export interface AuthMessageResponse {
  mensaje: string;
}
export interface LoginResponse {
  token: string;
}
export interface Perfil {
  id: number;
  username: string;
  rol: Rol;
  activo: boolean;
  nombres?: string | null;
  apellidos?: string | null;
  tipoDocumento?: string | null;
  numeroDocumento?: string | null;
  correo?: string | null;
  telefono?: string | null;
}
