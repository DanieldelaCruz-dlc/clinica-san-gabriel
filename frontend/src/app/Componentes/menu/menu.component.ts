import { Component } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../Servicios/auth.service';

interface MenuItem {
  label: string;
  path: string;
  icon: string;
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
  constructor(
    public auth: AuthService,
    private router: Router,
  ) {}

  get items(): MenuItem[] {
    switch (this.auth.perfil()?.rol) {
      case 'ADMIN':
        return [
          { label: 'Dashboard / Resumen', path: '/resumen', icon: '⌂' },
          { label: 'Agenda de citas', path: '/citas', icon: '▦' },
          { label: 'Pacientes', path: '/pacientes', icon: '♧' },
          { label: 'Médicos', path: '/medicos', icon: '✚' },
          { label: 'Especialidades', path: '/especialidades', icon: '◈' },
          { label: 'Usuarios y Papelera', path: '/usuarios', icon: '♙' },
        ];
      case 'RECEPCION':
        return [
          { label: 'Agenda de citas', path: '/citas', icon: '▦' },
          { label: 'Pacientes', path: '/pacientes', icon: '♧' },
        ];
      case 'MEDICO':
        return [
          { label: 'Agenda de citas', path: '/citas', icon: '▦' },
          { label: 'Mis atenciones', path: '/atenciones', icon: '▤' },
        ];
      case 'PACIENTE':
        return [
          { label: 'Inicio / Mis citas', path: '/portal-paciente', icon: '⌂' },
          { label: 'Reservar cita', path: '/reservar-cita', icon: '+' },
          { label: 'Mi perfil', path: '/mi-perfil', icon: '♙' },
        ];
      default:
        return [];
    }
  }

  get saludo(): string {
    const hora = new Date().getHours();
    return hora < 12 ? 'Buenos días' : hora < 19 ? 'Buenas tardes' : 'Buenas noches';
  }

  get nombreUsuario(): string {
    const perfil = this.auth.perfil();
    const nombre = `${perfil?.nombres ?? ''} ${perfil?.apellidos ?? ''}`.trim();
    return nombre || perfil?.username || 'Usuario';
  }

  salir(): void {
    this.auth.limpiarSesion();
    void this.router.navigateByUrl('/login');
  }
}
