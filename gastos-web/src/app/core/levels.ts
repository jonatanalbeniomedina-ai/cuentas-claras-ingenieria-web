import { BudgetLevel } from './models';

/**
 * Textos de los niveles de alerta de un presupuesto.
 *
 * @author jmedina
 */
const LABELS: Record<BudgetLevel, string> = {
  OK: 'Dentro del límite',
  WARNING: 'Cerca del límite',
  EXCEEDED: 'Límite superado',
};

/** Texto en español del nivel de alerta. @author jmedina */
export function levelLabel(level: BudgetLevel): string {
  return LABELS[level];
}

/** Ancho (0 a 100) de una barra de progreso a partir de un porcentaje que puede pasar de 100. @author jmedina */
export function barWidth(percent: number): number {
  return Math.max(0, Math.min(100, percent));
}
