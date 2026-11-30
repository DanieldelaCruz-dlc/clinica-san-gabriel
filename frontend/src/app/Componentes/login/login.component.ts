import { Component, OnInit, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../Servicios/auth.service';
import { mensajeError, requerido, hoyLocal } from '../../shared/form-utils';

function contrasenasCoinciden(control: AbstractControl): ValidationErrors | null {
  return control.get('password')?.value === control.get('confirmarPassword')?.value
    ? null
    : { noCoinciden: true };
}

type ConsentimientoLegal = 'terminos' | 'datosPersonales';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent implements OnInit {
  private fb = inject(FormBuilder);
  private readonly usuarioRecordadoKey = 'san-gabriel-usuario-recordado';

  form = this.fb.nonNullable.group({
    username: ['', [Validators.required, requerido]],
    password: ['', Validators.required],
    remember: [false],
  });
  registroForm = this.fb.nonNullable.group(
    {
      tipoDocumento: ['D.N.I.'],
      documento: ['', [Validators.required, Validators.pattern(/^\d{8}$/)]],
      nombres: ['', [Validators.required, Validators.pattern(/^[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\s'-]{2,80}$/)]],
      apellidos: ['', [Validators.required, Validators.pattern(/^[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\s'-]{2,80}$/)]],
      fechaNacimiento: ['', Validators.required],
      correo: ['', [Validators.required, Validators.email]],
      celular: ['', [Validators.required, Validators.pattern(/^\d{9}$/)]],
      password: ['', [Validators.required, Validators.minLength(8)]],
      confirmarPassword: ['', Validators.required],
      terminos: [false, Validators.requiredTrue],
      datosPersonales: [false, Validators.requiredTrue],
    },
    { validators: contrasenasCoinciden },
  );
  correoRecuperacionForm = this.fb.nonNullable.group({
    identificador: ['', Validators.required],
  });
  datosRecuperacionForm = this.fb.nonNullable.group({
    dni: ['', [Validators.required, Validators.pattern(/^\d{8}$/)]],
    fechaNacimiento: ['', Validators.required],
  });

  fechaMaxima = hoyLocal();
  vista: 'login' | 'registro' = 'login';
  recuperacionModo: '' | 'correo' | 'datos' = '';
  error = '';
  aviso = '';
  registroAviso = '';
  recuperacionMensaje = '';
  enviando = false;
  visible = false;
  registroVisible = false;
  confirmarVisible = false;
  ayudaAbierta = false;
  recuperacionAbierta = false;
  tipoLegal: ConsentimientoLegal | null = null;

  constructor(
    private auth: AuthService,
    private router: Router,
    private route: ActivatedRoute,
  ) {}

  ngOnInit(): void {
    const usuarioRecordado = localStorage.getItem(this.usuarioRecordadoKey);
    if (usuarioRecordado) {
      this.form.patchValue({ username: usuarioRecordado, remember: true });
    }
    this.aviso =
      this.route.snapshot.queryParamMap.get('sesion') === 'expirada'
        ? 'Tu sesión terminó. Ingresa nuevamente.'
        : '';
    this.auth.asegurarSesion().subscribe((activa) => {
      if (activa) void this.router.navigateByUrl('/citas');
    });
  }

  ingresar(): void {
    if (this.enviando) return;
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    this.enviando = true;
    this.error = '';
    const { username, password, remember } = this.form.getRawValue();
    const datos = { username: username.trim(), password };
    this.auth
      .login(datos)
      .pipe(finalize(() => (this.enviando = false)))
      .subscribe({
        next: () => {
          if (remember) localStorage.setItem(this.usuarioRecordadoKey, datos.username);
          else localStorage.removeItem(this.usuarioRecordadoKey);
          const destino = this.route.snapshot.queryParamMap.get('returnUrl');
          void this.router.navigateByUrl(
            destino?.startsWith('/') && !destino.startsWith('//') && !destino.startsWith('/login')
              ? destino
              : '/citas',
          );
        },
        error: (error) => (this.error = mensajeError(error)),
      });
  }

  actualizarRecordar(): void {
    if (!this.form.controls.remember.value) {
      localStorage.removeItem(this.usuarioRecordadoKey);
    }
  }

  actualizarDocumento(tipoDocumento: string = this.registroForm.controls.tipoDocumento.value): void {
    const documento = this.registroForm.controls.documento;
    const esDni = tipoDocumento === 'D.N.I.';
    documento.setValidators([
      Validators.required,
      Validators.pattern(esDni ? /^\d{8}$/ : /^[a-zA-Z0-9-]{5,20}$/),
    ]);
    documento.updateValueAndValidity();
  }

  interceptarConsentimiento(tipo: ConsentimientoLegal, evento: MouseEvent): void {
    if (!this.registroForm.controls[tipo].value) {
      evento.preventDefault();
      this.abrirLegal(tipo);
    }
  }

  abrirLegal(tipo: ConsentimientoLegal): void {
    this.tipoLegal = tipo;
  }

  cerrarLegal(aceptar: boolean): void {
    if (!this.tipoLegal) return;
    const consentimiento = this.registroForm.controls[this.tipoLegal];
    consentimiento.setValue(aceptar);
    consentimiento.markAsTouched();
    this.tipoLegal = null;
  }

  registrar(): void {
    this.registroForm.markAllAsTouched();
    if (this.registroForm.invalid) return;
    this.registroAviso =
      'Tu solicitud de cuenta quedó preparada y está pendiente de aprobación. El registro en línea aún no está conectado; comunícate con la clínica para completar el proceso.';
    this.mostrarLogin();
  }

  mostrarRegistro(): void {
    this.error = '';
    this.registroAviso = '';
    this.vista = 'registro';
  }

  mostrarLogin(): void {
    this.vista = 'login';
    this.form.markAsUntouched();
    this.registroForm.reset();
    this.actualizarDocumento();
  }

  abrirRecuperacion(): void {
    this.recuperacionAbierta = true;
    this.recuperacionModo = '';
    this.recuperacionMensaje = '';
    this.correoRecuperacionForm.reset();
    this.datosRecuperacionForm.reset();
  }

  cerrarRecuperacion(): void {
    this.recuperacionAbierta = false;
    this.recuperacionModo = '';
    this.recuperacionMensaje = '';
  }

  seleccionarRecuperacion(modo: 'correo' | 'datos'): void {
    this.recuperacionModo = modo;
    this.recuperacionMensaje = '';
  }

  solicitarRecuperacionCorreo(): void {
    this.correoRecuperacionForm.markAllAsTouched();
    if (this.correoRecuperacionForm.invalid) return;
    this.recuperacionMensaje =
      'No se envió ninguna solicitud porque la recuperación aún no está conectada al servidor. Comunícate con soporte de la clínica para restablecer tu contraseña.';
  }

  solicitarRecuperacionDatos(): void {
    this.datosRecuperacionForm.markAllAsTouched();
    if (this.datosRecuperacionForm.invalid) return;
    this.recuperacionMensaje =
      'No podemos validar identidad desde este formulario. Por seguridad, comunícate con soporte de TI de la clínica para recibir ayuda.';
  }
}
