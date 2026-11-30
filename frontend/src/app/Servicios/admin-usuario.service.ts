import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Rol } from '../modelos/auth';
import { UsuarioAdmin } from '../modelos/usuario-admin';

@Injectable({ providedIn: 'root' })
export class AdminUsuarioService {
  private readonly url = `${environment.apiUrl}/admin/usuarios`;

  constructor(private http: HttpClient) {}

  listarActivos(): Observable<UsuarioAdmin[]> {
    return this.http.get<UsuarioAdmin[]>(this.url);
  }

  listarPapelera(): Observable<UsuarioAdmin[]> {
    return this.http.get<UsuarioAdmin[]>(`${this.url}/papelera`);
  }

  actualizarRol(id: number, rol: Rol): Observable<UsuarioAdmin> {
    return this.http.patch<UsuarioAdmin>(`${this.url}/${id}/rol`, { rol });
  }

  actualizarEstado(id: number, estado: boolean): Observable<UsuarioAdmin> {
    return this.http.patch<UsuarioAdmin>(`${this.url}/${id}/estado`, { estado });
  }

  enviarAPapelera(id: number): Observable<{ mensaje: string }> {
    return this.http.delete<{ mensaje: string }>(`${this.url}/${id}`);
  }

  restaurar(id: number): Observable<{ mensaje: string }> {
    return this.http.patch<{ mensaje: string }>(`${this.url}/${id}/restaurar`, {});
  }

  eliminarDefinitivamente(id: number): Observable<{ mensaje: string }> {
    return this.http.delete<{ mensaje: string }>(`${this.url}/${id}/definitivo`);
  }
}
