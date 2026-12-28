/**
 * Ayudas de fechas con la hora local (toISOString usa UTC y de noche daría el día siguiente en Colombia).
 *
 * @author jmedina
 */

/** Fecha de hoy en formato aaaa-mm-dd según la hora local. @author jmedina */
export function todayIso(now: Date = new Date()): string {
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${m}-${d}`;
}

/** Mes actual en formato aaaa-mm según la hora local. @author jmedina */
export function currentMonth(now: Date = new Date()): string {
  return todayIso(now).slice(0, 7);
}
