import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService, errorText } from '../core/auth';

/**
 * Pantalla para crear una cuenta nueva.
 *
 * @author jmedina
 */
@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <main class="auth-page">
      <section class="card">
        <h1>Crear cuenta</h1>
        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <div class="field">
            <label for="name">Nombre</label>
            <input id="name" type="text" formControlName="name" autocomplete="name" />
            @if (form.controls.name.touched && form.controls.name.invalid) {
              <span class="hint">El nombre es obligatorio.</span>
            }
          </div>
          <div class="field">
            <label for="email">Correo</label>
            <input id="email" type="email" formControlName="email" autocomplete="email" />
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <span class="hint">Escribe un correo válido.</span>
            }
          </div>
          <div class="field">
            <label for="password">Contraseña (mínimo 8 caracteres)</label>
            <input
              id="password"
              type="password"
              formControlName="password"
              autocomplete="new-password"
            />
            @if (form.controls.password.touched && form.controls.password.invalid) {
              <span class="hint">Usa al menos 8 caracteres.</span>
            }
          </div>
          @if (error()) {
            <div class="error" role="alert">{{ error() }}</div>
          }
          <button class="btn" type="submit" [disabled]="busy()">
            {{ busy() ? 'Creando…' : 'Crear cuenta' }}
          </button>
        </form>
        <p class="muted">¿Ya tienes cuenta? <a routerLink="/login">Ingresa</a></p>
      </section>
    </main>
  `,
})
export class Register {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  /** Valida el formulario y crea la cuenta. @author jmedina */
  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set('');
    const { name, email, password } = this.form.getRawValue();
    this.auth.register(name, email, password).subscribe({
      next: () => void this.router.navigate(['/']),
      error: (e) => {
        this.error.set(errorText(e));
        this.busy.set(false);
      },
    });
  }
}
