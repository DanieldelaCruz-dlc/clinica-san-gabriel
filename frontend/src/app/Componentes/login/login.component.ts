import { Component, OnInit, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Observable, finalize } from 'rxjs';
import { AuthService } from '../../Servicios/auth.service';
import { mensajeError, requerido, hoyLocal } from '../../shared/form-utils';
import { RecoveryCodeResponse, RegisterRequest } from '../../modelos/auth';

function contrasenasCoinciden(control: AbstractControl): ValidationErrors | null {
  return control.get('password')?.value === control.get('confirmarPassword')?.value
    ? null
    : { noCoinciden: true };
}

function nuevasContrasenasCoinciden(control: AbstractControl): ValidationErrors | null {
  return control.get('nuevaPassword')?.value === control.get('confirmarPassword')?.value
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
  restablecerForm = this.fb.nonNullable.group(
    {
      codigo: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]],
      nuevaPassword: ['', [Validators.required, Validators.minLength(8)]],
      confirmarPassword: ['', Validators.required],
    },
    { validators: nuevasContrasenasCoinciden },
  );

  fechaMaxima = hoyLocal();
  vista: 'login' | 'registro' = 'login';
  recuperacionModo: '' | 'correo' | 'datos' = '';
  recuperacionPaso: 'metodo' | 'solicitud' | 'codigo' = 'metodo';
  error = '';
  aviso = '';
  registroAviso = '';
  registroError = '';
  recuperacionMensaje = '';
  recuperacionError = '';
  recuperacionExito = '';
  identificadorRecuperacion = '';
  codigoDemo = '';
  enviando = false;
  registrando = false;
  solicitandoCodigo = false;
  restableciendo = false;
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
      if (activa) void this.router.navigateByUrl(this.destinoPorRol());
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
        next: (perfil) => {
          if (remember) localStorage.setItem(this.usuarioRecordadoKey, datos.username);
          else localStorage.removeItem(this.usuarioRecordadoKey);
          const destino = this.route.snapshot.queryParamMap.get('returnUrl');
          const destinoSeguro =
            perfil.rol !== 'PACIENTE' &&
            destino !== null &&
            destino.startsWith('/') &&
            !destino.startsWith('//') &&
            !destino.startsWith('/login')
              ? destino
              : null;
          void this.router.navigateByUrl(
            perfil.rol === 'PACIENTE'
              ? '/portal-paciente'
              : (destinoSeguro ?? '/citas'),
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
    if (this.registroForm.invalid || this.registrando) return;
    this.registrando = true;
    this.registroError = '';
    const form = this.registroForm.getRawValue();
    const datos: RegisterRequest = {
      tipoDocumento: form.tipoDocumento,
      numeroDocumento: form.documento.trim(),
      nombres: form.nombres.trim(),
      apellidos: form.apellidos.trim(),
      fechaNacimiento: form.fechaNacimiento,
      correo: form.correo.trim(),
      telefono: form.celular.trim(),
      password: form.password,
      terminos: form.terminos,
      datosPersonales: form.datosPersonales,
    };
    this.auth
      .register(datos)
      .pipe(finalize(() => (this.registrando = false)))
      .subscribe({
        next: (respuesta) => {
          this.registroAviso = respuesta.mensaje;
          this.form.patchValue({ username: respuesta.username, password: '' });
          this.mostrarLogin();
        },
        error: (error) => (this.registroError = mensajeError(error)),
      });
  }

  mostrarRegistro(): void {
    this.error = '';
    this.registroAviso = '';
    this.registroError = '';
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
    this.recuperacionPaso = 'metodo';
    this.recuperacionMensaje = '';
    this.recuperacionError = '';
    this.recuperacionExito = '';
    this.codigoDemo = '';
    this.correoRecuperacionForm.reset();
    this.datosRecuperacionForm.reset();
    this.restablecerForm.reset();
  }

  cerrarRecuperacion(): void {
    this.recuperacionAbierta = false;
    this.recuperacionModo = '';
    this.recuperacionPaso = 'metodo';
    this.recuperacionMensaje = '';
    this.recuperacionError = '';
    this.codigoDemo = '';
    this.identificadorRecuperacion = '';
    this.correoRecuperacionForm.reset();
    this.datosRecuperacionForm.reset();
    this.restablecerForm.reset();
  }

  seleccionarRecuperacion(modo: 'correo' | 'datos'): void {
    this.recuperacionModo = modo;
    this.recuperacionPaso = 'solicitud';
    this.recuperacionMensaje = '';
    this.recuperacionError = '';
  }

  solicitarRecuperacionCorreo(): void {
    this.correoRecuperacionForm.markAllAsTouched();
    if (this.correoRecuperacionForm.invalid || this.solicitandoCodigo) return;
    const identificador = this.correoRecuperacionForm.controls.identificador.value.trim();
    this.solicitarCodigo(this.auth.recoverByEmail(identificador), identificador);
  }

  solicitarRecuperacionDatos(): void {
    this.datosRecuperacionForm.markAllAsTouched();
    if (this.datosRecuperacionForm.invalid || this.solicitandoCodigo) return;
    const { dni, fechaNacimiento } = this.datosRecuperacionForm.getRawValue();
    this.solicitarCodigo(this.auth.recoverByData(dni.trim(), fechaNacimiento), dni.trim());
  }

  restablecerContrasena(): void {
    this.restablecerForm.markAllAsTouched();
    if (this.restablecerForm.invalid || this.restableciendo) return;
    this.restableciendo = true;
    this.recuperacionError = '';
    const { codigo, nuevaPassword } = this.restablecerForm.getRawValue();
    this.auth
      .resetPassword(this.identificadorRecuperacion, codigo.trim(), nuevaPassword)
      .pipe(finalize(() => (this.restableciendo = false)))
      .subscribe({
        next: (respuesta) => {
          if (this.recuperacionModo === 'datos') {
            this.form.patchValue({ username: this.identificadorRecuperacion });
          }
          this.cerrarRecuperacion();
          this.recuperacionExito = respuesta.mensaje;
        },
        error: (error) => (this.recuperacionError = mensajeError(error)),
      });
  }

  volverARecuperacion(): void {
    this.recuperacionPaso = 'solicitud';
    this.codigoDemo = '';
    this.recuperacionMensaje = '';
    this.recuperacionError = '';
    this.restablecerForm.reset();
  }

  private solicitarCodigo(
    solicitud: Observable<RecoveryCodeResponse>,
    identificador: string,
  ): void {
    this.solicitandoCodigo = true;
    this.recuperacionError = '';
    this.recuperacionMensaje = '';
    solicitud.pipe(finalize(() => (this.solicitandoCodigo = false))).subscribe({
      next: (respuesta) => {
        this.identificadorRecuperacion = identificador;
        this.recuperacionMensaje = respuesta.mensaje;
        this.codigoDemo = respuesta.debugCodigo ?? '';
        this.recuperacionPaso = 'codigo';
        this.restablecerForm.reset();
      },
      error: (error) => (this.recuperacionError = mensajeError(error)),
    });
  }

  private destinoPorRol(): string {
    return this.auth.perfil()?.rol === 'PACIENTE' ? '/portal-paciente' : '/citas';
  }
}
