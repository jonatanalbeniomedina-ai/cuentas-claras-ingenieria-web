/**
 * Modelos de datos que intercambia el front con la API.
 *
 * @author jmedina
 */
export type MovementType = 'EXPENSE' | 'INCOME';
export type BudgetLevel = 'OK' | 'WARNING' | 'EXCEEDED';

export interface Category {
  id: number;
  name: string;
  type: MovementType;
}

export interface Movement {
  id: number;
  categoryId: number;
  categoryName: string;
  type: MovementType;
  amount: number;
  occurredOn: string;
  description: string | null;
}

export interface MovementRequest {
  categoryId: number;
  amount: number;
  occurredOn: string;
  description: string | null;
}

export interface BudgetStatus {
  id: number;
  categoryId: number;
  categoryName: string;
  month: string;
  limitAmount: number;
  spent: number;
  percentage: number;
  level: BudgetLevel;
}

export interface Goal {
  id: number;
  name: string;
  targetAmount: number;
  savedAmount: number;
  dueDate: string | null;
  progressPercent: number;
  completed: boolean;
}

export interface CategoryTotal {
  categoryName: string;
  total: number;
}

export interface Summary {
  month: string;
  income: number;
  expenses: number;
  balance: number;
  expensesByCategory: CategoryTotal[];
}

export interface AuthResponse {
  token: string;
  name: string;
}
