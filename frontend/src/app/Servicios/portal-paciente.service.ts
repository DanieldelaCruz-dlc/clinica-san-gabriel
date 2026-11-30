import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  AtencionPaciente,
  CitaPaciente,
  EspecialidadPaciente,
  MedicoPaciente,
  PerfilPaciente,
  ReservarCitaPaciente,
} from '../modelos/portal-paciente';

@Injectable({ providedIn: 'root' })
export class PortalPacienteService {
  private readonly url = `${environment.apiUrl}/portal-paciente`;

  constructor(private http: HttpClient) {}

  perfil(): Observable<PerfilPaciente> {
    return this.http.get<PerfilPaciente>(`${this.url}/perfil`);
  }

  misCitas(): Observable<CitaPaciente[]> {
    return this.http.get<CitaPaciente[]>(`${this.url}/mis-citas`);
  }

  misAtenciones(): Observable<AtencionPaciente[]> {
    return this.http.get<AtencionPaciente[]>(`${this.url}/mis-atenciones`);
  }

  especialidades(): Observable<EspecialidadPaciente[]> {
    return this.http.get<EspecialidadPaciente[]>(`${this.url}/especialidades`);
  }

  medicos(especialidadId: number): Observable<MedicoPaciente[]> {
    return this.http.get<MedicoPaciente[]>(`${this.url}/medicos`, {
      params: { especialidadId },
    });
  }

  reservar(datos: ReservarCitaPaciente): Observable<CitaPaciente> {
    return this.http.post<CitaPaciente>(`${this.url}/citas`, datos);
  }

  cancelar(id: number): Observable<CitaPaciente> {
    return this.http.patch<CitaPaciente>(`${this.url}/citas/${id}/cancelar`, null);
  }
}
