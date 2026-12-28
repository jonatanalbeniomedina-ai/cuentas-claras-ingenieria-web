import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService, authInterceptor } from './auth';
import { API_URL } from './config';

/**
 * Pruebas de la sesión: guarda y borra el token, lo agrega a las peticiones y cierra sesión con un 401.
 *
 * @author jmedina
 */
describe('AuthService', () => {
  let auth: AuthService;
  let http: HttpTestingController;
  let client: HttpClient;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'login', children: [] }]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    client = TestBed.inject(HttpClient);
  });

  it('guarda el token al iniciar sesión y lo borra al salir', () => {
    auth.login('a@mail.test', 'Clave12345').subscribe();
    http.expectOne(`${API_URL}/auth/login`).flush({ token: 'abc', name: 'Ana' });
    expect(auth.loggedIn()).toBe(true);
    expect(auth.name()).toBe('Ana');
    expect(sessionStorage.getItem('cc_token')).toBe('abc');

    auth.logout();
    expect(auth.loggedIn()).toBe(false);
    expect(sessionStorage.getItem('cc_token')).toBeNull();
  });

  it('agrega el encabezado Authorization a las peticiones a la API', () => {
    auth.token.set('tok123');
    client.get(`${API_URL}/categories`).subscribe();
    const req = http.expectOne(`${API_URL}/categories`);
    expect(req.request.headers.get('Authorization')).toBe('Bearer tok123');
    req.flush([]);
  });

  it('no manda el token a otras direcciones', () => {
    auth.token.set('tok123');
    client.get('https://otro-sitio.test/datos').subscribe();
    const req = http.expectOne('https://otro-sitio.test/datos');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('cierra la sesión si la API responde 401 con un token guardado', () => {
    auth.token.set('vencido');
    client.get(`${API_URL}/transactions`).subscribe({ error: () => undefined });
    http
      .expectOne(`${API_URL}/transactions`)
      .flush({}, { status: 401, statusText: 'Unauthorized' });
    expect(auth.loggedIn()).toBe(false);
  });
});
