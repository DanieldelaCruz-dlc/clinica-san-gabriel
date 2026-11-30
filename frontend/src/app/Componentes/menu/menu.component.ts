import { Component } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../Servicios/auth.service';

interface MenuItem {
  label: string;
  path: string;
  icon: string;
  exact?: boolean;
}

@Component({
  selector: 'app-menu',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './menu.component.html',
  styleUrl: './menu.component.scss',
})
export class MenuComponent {
  abierto = false;
  ayudaAbierta = false;

  constructor(
    public auth: AuthService,
    private router: Router,
  ) {}

  get items(): MenuItem[] {
    switch (this.auth.perfil()?.rol) {
      case 'ADMIN':
        return [
          { label: 'Panel General', path: '/resumen', icon: 'home' },
          { label: 'Agenda de Citas', path: '/citas', icon: 'calendar' },
          { label: 'Pacientes', path: '/pacientes', icon: 'users' },
          { label: 'Médicos', path: '/medicos', icon: 'doctor' },
          { label: 'Especialidades', path: '/especialidades', icon: 'specialty' },
          { label: 'Usuarios y Papelera', path: '/usuarios', icon: 'people' },
        ];
      case 'RECEPCION':
        return [
          { label: 'Agenda de Citas', path: '/citas', icon: 'calendar' },
          { label: 'Pacientes', path: '/pacientes', icon: 'users' },
        ];
      case 'MEDICO':
        return [
          { label: 'Mi Agenda del Día', path: '/citas', icon: 'calendar' },
          { label: 'Atenciones Médicas', path: '/atenciones', icon: 'clipboard' },
        ];
      case 'PACIENTE':
        return [
          { label: 'Inicio', path: '/portal-paciente', icon: 'home', exact: true },
          { label: 'Mis Citas', path: '/portal-paciente/mis-citas', icon: 'calendar' },
          { label: 'Atenciones y Recetas', path: '/portal-paciente/atenciones', icon: 'clipboard' },
          { label: 'Reservar Cita', path: '/portal-paciente/reservar', icon: 'plus' },
          { label: 'Mi Perfil', path: '/portal-paciente/perfil', icon: 'profile' },
        ];
      default:
        return [];
    }
  }

  get nombreUsuario(): string {
    const perfil = this.auth.perfil();
    const nombre = `${perfil?.nombres ?? ''} ${perfil?.apellidos ?? ''}`.trim();
    return nombre || perfil?.username || 'Usuario';
  }

  get documentoUsuario(): string {
    const perfil = this.auth.perfil();
    return perfil?.numeroDocumento || perfil?.username || '';
  }

  get tituloSeccion(): string {
    const ruta = this.router.url.split('?')[0];
    const item = this.items.find((opcion) => opcion.path === ruta);
    if (item) return item.label;
    if (ruta === '/portal-paciente/reservar') return 'Reservar Cita';
    if (ruta === '/portal-paciente/perfil') return 'Mi Perfil';
    if (ruta === '/portal-paciente/atenciones') return 'Atenciones y Recetas';
    if (ruta === '/portal-paciente/mis-citas') return 'Mis Citas';
    return 'Clínica San Gabriel';
  }

  get mostrarRetroceso(): boolean {
    return (
      this.auth.perfil()?.rol === 'PACIENTE' && this.router.url.split('?')[0] !== '/portal-paciente'
    );
  }

  get saludo(): string {
    const hora = new Date().getHours();
    return hora < 12 ? 'Buenos días' : hora < 19 ? 'Buenas tardes' : 'Buenas noches';
  }

  volver(): void {
    void this.router.navigateByUrl('/portal-paciente');
  }

  salir(): void {
    this.auth.limpiarSesion();
    void this.router.navigateByUrl('/login');
  }
}
