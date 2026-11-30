import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, forkJoin } from 'rxjs';
import { AuthService } from '../../Servicios/auth.service';
import { AdminUsuarioService } from '../../Servicios/admin-usuario.service';
import { FiltroRol, UsuarioAdmin } from '../../modelos/usuario-admin';
import { Rol } from '../../modelos/auth';
import { mensajeError } from '../../shared/form-utils';

type PestanaUsuarios = 'activos' | 'papelera';
type AccionPapelera = 'enviar' | 'eliminar';

@Component({
  selector: 'app-usuarios-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './usuarios-admin.component.html',
  styleUrl: './usuarios-admin.component.scss',
})
export class UsuariosAdminComponent implements OnInit {
  readonly roles: Rol[] = ['ADMIN', 'MEDICO', 'RECEPCION', 'PACIENTE'];
  pestana: PestanaUsuarios = 'activos';
  usuarios: UsuarioAdmin[] = [];
  papelera: UsuarioAdmin[] = [];
  busqueda = '';
  filtroRol: FiltroRol = 'TODOS';
  cargando = false;
  guardandoId: number | null = null;
  error = '';
  exito = '';
  confirmacion: { usuario: UsuarioAdmin; accion: AccionPapelera } | null = null;

  constructor(
    private service: AdminUsuarioService,
    public auth: AuthService,
  ) {}

  ngOnInit(): void {
    this.cargarTodo();
  }

  get usuariosActivos(): number {
    return this.usuarios.filter((usuario) => usuario.estado === true).length;
  }

  contarRol(rol: Rol): number {
    return this.usuarios.filter((usuario) => usuario.estado === true && usuario.rol === rol).length;
  }

  get usuariosFiltrados(): UsuarioAdmin[] {
    const termino = this.busqueda.trim().toLocaleLowerCase('es');
    return this.usuarios.filter((usuario) => {
      const coincideRol = this.filtroRol === 'TODOS' || usuario.rol === this.filtroRol;
      const texto = [
        usuario.username,
        usuario.numeroDocumento ?? '',
        usuario.nombres ?? '',
        usuario.apellidos ?? '',
        usuario.correo ?? '',
      ]
        .join(' ')
        .toLocaleLowerCase('es');
      return coincideRol && texto.includes(termino);
    });
  }

  esMiCuenta(usuario: UsuarioAdmin): boolean {
    return usuario.username === this.auth.perfil()?.username;
  }

  seleccionarPestana(pestana: PestanaUsuarios): void {
    if (this.pestana === pestana) return;
    this.pestana = pestana;
    this.error = '';
    this.exito = '';
    this.busqueda = '';
    this.filtroRol = 'TODOS';
    if (pestana === 'activos') this.cargarActivos();
    else this.cargarPapelera();
  }

  cargarActivos(): void {
    this.cargando = true;
    this.error = '';
    this.service
      .listarActivos()
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (usuarios) => (this.usuarios = usuarios),
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  cargarTodo(): void {
    this.cargando = true;
    this.error = '';
    forkJoin({
      activos: this.service.listarActivos(),
      papelera: this.service.listarPapelera(),
    })
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: ({ activos, papelera }) => {
          this.usuarios = activos;
          this.papelera = papelera;
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  cargarPapelera(): void {
    this.cargando = true;
    this.error = '';
    this.service
      .listarPapelera()
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (usuarios) => (this.papelera = usuarios),
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  cambiarRol(usuario: UsuarioAdmin, rol: Rol): void {
    if (this.esMiCuenta(usuario) || rol === usuario.rol || this.guardandoId !== null) return;
    this.guardandoId = usuario.id;
    this.error = '';
    this.exito = '';
    this.service
      .actualizarRol(usuario.id, rol)
      .pipe(finalize(() => (this.guardandoId = null)))
      .subscribe({
        next: (actualizado) => {
          this.reemplazarUsuario(actualizado);
          this.exito = `Rol actualizado para ${actualizado.username}.`;
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  cambiarEstado(usuario: UsuarioAdmin): void {
    if (this.esMiCuenta(usuario) || this.guardandoId !== null) return;
    this.guardandoId = usuario.id;
    this.error = '';
    this.exito = '';
    this.service
      .actualizarEstado(usuario.id, !usuario.estado)
      .pipe(finalize(() => (this.guardandoId = null)))
      .subscribe({
        next: (actualizado) => {
          this.reemplazarUsuario(actualizado);
          this.exito = actualizado.estado ? 'Cuenta activada.' : 'Cuenta desactivada.';
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  pedirConfirmacion(usuario: UsuarioAdmin, accion: AccionPapelera): void {
    this.error = '';
    this.confirmacion = { usuario, accion };
  }

  ejecutarAccion(): void {
    const pendiente = this.confirmacion;
    if (!pendiente || this.guardandoId !== null) return;
    const { usuario, accion } = pendiente;
    this.guardandoId = usuario.id;
    this.error = '';
    this.exito = '';
    const peticion =
      accion === 'enviar'
        ? this.service.enviarAPapelera(usuario.id)
        : this.service.eliminarDefinitivamente(usuario.id);
    peticion
      .pipe(finalize(() => (this.guardandoId = null)))
      .subscribe({
        next: (respuesta) => {
          this.confirmacion = null;
          this.exito = respuesta.mensaje;
          this.cargarTodo();
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  restaurar(usuario: UsuarioAdmin): void {
    if (this.guardandoId !== null) return;
    this.guardandoId = usuario.id;
    this.error = '';
    this.exito = '';
    this.service
      .restaurar(usuario.id)
      .pipe(finalize(() => (this.guardandoId = null)))
      .subscribe({
        next: (respuesta) => {
          this.exito = respuesta.mensaje;
          this.cargarTodo();
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  nombreCompleto(usuario: UsuarioAdmin): string {
    return `${usuario.nombres ?? ''} ${usuario.apellidos ?? ''}`.trim() || 'Sin nombre registrado';
  }

  private reemplazarUsuario(actualizado: UsuarioAdmin): void {
    this.usuarios = this.usuarios.map((usuario) =>
      usuario.id === actualizado.id ? actualizado : usuario,
    );
  }
}
