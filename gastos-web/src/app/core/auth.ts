import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { tap } from 'rxjs';
import { API_URL } from './config';
import { AuthResponse } from './models';

const TOKEN_KEY = 'cc_token';
const NAME_KEY = 'cc_name';

/**
 * Estado de la sesión: guarda el token y el nombre en sessionStorage (se borran al cerrar la pestaña).
 *
 * @author jmedina
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  readonly token = signal<string | null>(sessionStorage.getItem(TOKEN_KEY));
  readonly name = signal<string>(sessionStorage.getItem(NAME_KEY) ?? '');
  readonly loggedIn = computed(() => this.token() !== null);

  /** Inicia sesión con correo y contraseña. @author jmedina */
  login(email: string, password: string) {
    return this.http
      .post<AuthResponse>(`${API_URL}/auth/login`, { email, password })
      .pipe(tap((r) => this.save(r)));
  }

  /** Crea una cuenta nueva y deja la sesión abierta. @author jmedina */
  register(name: string, email: string, password: string) {
    return this.http
      .post<AuthResponse>(`${API_URL}/auth/register`, { name, email, password })
      .pipe(tap((r) => this.save(r)));
  }

  /** Cierra la sesión y vuelve a la pantalla de ingreso. @author jmedina */
  logout(): void {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(NAME_KEY);
    this.token.set(null);
    this.name.set('');
    void this.router.navigate(['/login']);
  }

  private save(r: AuthResponse): void {
    sessionStorage.setItem(TOKEN_KEY, r.token);
    sessionStorage.setItem(NAME_KEY, r.name);
    this.token.set(r.token);
    this.name.set(r.name);
  }
}

/** Agrega el token a cada petición a la API y cierra la sesión si el servidor responde 401. @author jmedina */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token();
  const isApi = req.url.startsWith(API_URL);
  const withToken =
    token && isApi ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
  return next(withToken).pipe(
    tap({
      error: (e: unknown) => {
        const isAuthCall = req.url.includes('/auth/');
        if (e instanceof HttpErrorResponse && e.status === 401 && token && !isAuthCall) {
          auth.logout();
        }
      },
    }),
  );
};

/** Solo deja entrar a las pantallas privadas si hay sesión; si no, envía al ingreso. @author jmedina */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.loggedIn() ? true : inject(Router).createUrlTree(['/login']);
};

/** Texto de error para mostrar al usuario a partir de la respuesta de la API. @author jmedina */
export function errorText(e: unknown): string {
  if (e instanceof HttpErrorResponse) {
    const body = e.error as { error?: string; fields?: Record<string, string> } | null;
    if (body?.fields) {
      return Object.values(body.fields).join('. ');
    }
    if (body?.error) {
      return body.error;
    }
    if (e.status === 0) {
      return 'No se pudo conectar con el servidor. Intenta de nuevo en un momento.';
    }
  }
  return 'Ocurrió un error inesperado.';
}
