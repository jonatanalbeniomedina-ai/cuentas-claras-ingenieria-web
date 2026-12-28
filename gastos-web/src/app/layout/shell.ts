import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth';

/**
 * Marco de las pantallas privadas: encabezado con el menú, el nombre del usuario y el cierre de sesión.
 *
 * @author jmedina
 */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  styles: `
    header {
      background: var(--brand);
      color: #fff;
    }
    .bar-top {
      max-width: 1000px;
      margin: 0 auto;
      padding: 0.6rem 1rem;
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.5rem 1.25rem;
    }
    .brand {
      font-weight: 700;
      font-size: 1.1rem;
      margin-right: auto;
    }
    nav {
      display: flex;
      gap: 0.25rem;
      flex-wrap: wrap;
    }
    nav a {
      color: #d7f3ef;
      text-decoration: none;
      padding: 0.35rem 0.7rem;
      border-radius: 8px;
    }
    nav a.activo {
      background: rgba(255, 255, 255, 0.18);
      color: #fff;
    }
    .user {
      display: flex;
      align-items: center;
      gap: 0.6rem;
      font-size: 0.9rem;
    }
    .user button {
      background: transparent;
      border: 1px solid #9fd8d1;
      color: #fff;
      border-radius: 8px;
      padding: 0.25rem 0.7rem;
      cursor: pointer;
      font: inherit;
    }
  `,
  template: `
    <header>
      <div class="bar-top">
        <span class="brand">Cuentas Claras</span>
        <nav aria-label="Principal">
          <a routerLink="/panel" routerLinkActive="activo">Panel</a>
          <a routerLink="/movimientos" routerLinkActive="activo">Movimientos</a>
          <a routerLink="/presupuestos" routerLinkActive="activo">Presupuestos</a>
          <a routerLink="/metas" routerLinkActive="activo">Metas</a>
        </nav>
        <div class="user">
          <span>{{ auth.name() }}</span>
          <button type="button" (click)="auth.logout()">Salir</button>
        </div>
      </div>
    </header>
    <main class="container"><router-outlet /></main>
  `,
})
export class Shell {
  protected readonly auth = inject(AuthService);
}
