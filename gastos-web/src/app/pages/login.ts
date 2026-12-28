import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService, errorText } from '../core/auth';

/**
 * Pantalla de ingreso con correo y contraseña.
 *
 * @author jmedina
 */
@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <main class="auth-page">
      <section class="card">
        <h1>Cuentas Claras</h1>
        <p class="muted">Ingresa para ver tus gastos.</p>
        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <div class="field">
            <label for="email">Correo</label>
            <input id="email" type="email" formControlName="email" autocomplete="email" />
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <span class="hint">Escribe un correo válido.</span>
            }
          </div>
          <div class="field">
            <label for="password">Contraseña</label>
            <input
              id="password"
              type="password"
              formControlName="password"
              autocomplete="current-password"
            />
            @if (form.controls.password.touched && form.controls.password.invalid) {
              <span class="hint">La contraseña es obligatoria.</span>
            }
          </div>
          @if (error()) {
            <div class="error" role="alert">{{ error() }}</div>
          }
          <button class="btn" type="submit" [disabled]="busy()">
            {{ busy() ? 'Ingresando…' : 'Ingresar' }}
          </button>
        </form>
        <p class="muted">¿No tienes cuenta? <a routerLink="/registro">Regístrate</a></p>
      </section>
    </main>
  `,
})
export class Login {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  /** Valida el formulario y pide el ingreso al servidor. @author jmedina */
  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set('');
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => void this.router.navigate(['/']),
      error: (e) => {
        this.error.set(errorText(e));
        this.busy.set(false);
      },
    });
  }
}
