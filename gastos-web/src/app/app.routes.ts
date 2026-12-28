import { Routes } from '@angular/router';
import { authGuard } from './core/auth';

/**
 * Rutas: ingreso y registro públicos; el resto (dentro del menú) exige sesión.
 *
 * @author jmedina
 */
export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./pages/login').then((m) => m.Login) },
  { path: 'registro', loadComponent: () => import('./pages/register').then((m) => m.Register) },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell').then((m) => m.Shell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'panel' },
      { path: 'panel', loadComponent: () => import('./pages/dashboard').then((m) => m.Dashboard) },
      {
        path: 'movimientos',
        loadComponent: () => import('./pages/movements').then((m) => m.Movements),
      },
      {
        path: 'presupuestos',
        loadComponent: () => import('./pages/budgets').then((m) => m.Budgets),
      },
      { path: 'metas', loadComponent: () => import('./pages/goals').then((m) => m.Goals) },
    ],
  },
  { path: '**', redirectTo: '' },
];
