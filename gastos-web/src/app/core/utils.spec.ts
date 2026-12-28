import { HttpErrorResponse } from '@angular/common/http';
import { errorText } from './auth';
import { currentMonth, todayIso } from './dates';
import { barWidth, levelLabel } from './levels';

/**
 * Pruebas de las ayudas de fechas, niveles de presupuesto y mensajes de error.
 *
 * @author jmedina
 */
describe('fechas', () => {
  it('usa la fecha local con ceros a la izquierda', () => {
    expect(todayIso(new Date(2026, 0, 5, 23, 30))).toBe('2026-01-05');
  });

  it('devuelve el mes en formato aaaa-mm', () => {
    expect(currentMonth(new Date(2026, 11, 31))).toBe('2026-12');
  });
});

describe('niveles de presupuesto', () => {
  it('traduce cada nivel', () => {
    expect(levelLabel('OK')).toBe('Dentro del límite');
    expect(levelLabel('WARNING')).toBe('Cerca del límite');
    expect(levelLabel('EXCEEDED')).toBe('Límite superado');
  });

  it('limita la barra entre 0 y 100', () => {
    expect(barWidth(-5)).toBe(0);
    expect(barWidth(63.4)).toBe(63.4);
    expect(barWidth(120)).toBe(100);
  });
});

describe('mensajes de error', () => {
  it('junta los campos inválidos que envía la API', () => {
    const e = new HttpErrorResponse({
      status: 400,
      error: { error: 'Datos inválidos', fields: { amount: 'El monto debe ser mayor que cero' } },
    });
    expect(errorText(e)).toBe('El monto debe ser mayor que cero');
  });

  it('usa el mensaje de la API cuando no hay campos', () => {
    const e = new HttpErrorResponse({
      status: 401,
      error: { error: 'Correo o contraseña incorrectos' },
    });
    expect(errorText(e)).toBe('Correo o contraseña incorrectos');
  });

  it('avisa cuando no hay conexión', () => {
    expect(errorText(new HttpErrorResponse({ status: 0 }))).toContain('No se pudo conectar');
  });
});
