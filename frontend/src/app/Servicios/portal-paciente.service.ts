import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { CitaResponse } from '../modelos/cita';
import {
  CitaPaciente,
  EspecialidadPaciente,
  MedicoPaciente,
  ReservarCitaPaciente,
} from '../modelos/portal-paciente';

@Injectable({ providedIn: 'root' })
export class PortalPacienteService {
  private readonly url = `${environment.apiUrl}/paciente`;

  constructor(private http: HttpClient) {}

  misCitas(): Observable<CitaPaciente[]> {
    return this.http.get<CitaPaciente[]>(`${this.url}/mis-citas`);
  }

  especialidades(): Observable<EspecialidadPaciente[]> {
    return this.http.get<EspecialidadPaciente[]>(`${this.url}/especialidades`);
  }

  medicos(idEspecialidad: number): Observable<MedicoPaciente[]> {
    return this.http.get<MedicoPaciente[]>(`${this.url}/medicos`, {
      params: { idEspecialidad },
    });
  }

  reservar(datos: ReservarCitaPaciente): Observable<CitaResponse> {
    return this.http.post<CitaResponse>(`${this.url}/reservar`, datos);
  }

  cancelar(id: number): Observable<CitaPaciente> {
    return this.http.patch<CitaPaciente>(`${this.url}/mis-citas/${id}/cancelar`, null);
  }
}
