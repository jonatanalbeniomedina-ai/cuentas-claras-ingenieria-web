import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API_URL } from './config';
import {
  BudgetStatus,
  Category,
  Goal,
  Movement,
  MovementRequest,
  MovementType,
  Summary,
} from './models';

/**
 * Cliente de la API de Cuentas Claras: un método por cada operación del back.
 *
 * @author jmedina
 */
@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  /** Categorías del usuario, con filtro opcional por tipo. @author jmedina */
  categories(type?: MovementType) {
    const params = type ? new HttpParams().set('type', type) : undefined;
    return this.http.get<Category[]>(`${API_URL}/categories`, { params });
  }

  /** Movimientos con filtros opcionales de mes, categoría y tipo. @author jmedina */
  movements(filters: { month?: string; categoryId?: number; type?: MovementType }) {
    let params = new HttpParams();
    if (filters.month) params = params.set('month', filters.month);
    if (filters.categoryId) params = params.set('categoryId', filters.categoryId);
    if (filters.type) params = params.set('type', filters.type);
    return this.http.get<Movement[]>(`${API_URL}/transactions`, { params });
  }

  /** Registra un movimiento. @author jmedina */
  createMovement(body: MovementRequest) {
    return this.http.post<Movement>(`${API_URL}/transactions`, body);
  }

  /** Borra un movimiento. @author jmedina */
  deleteMovement(id: number) {
    return this.http.delete<void>(`${API_URL}/transactions/${id}`);
  }

  /** Resumen del mes (aaaa-mm). @author jmedina */
  summary(month: string) {
    return this.http.get<Summary>(`${API_URL}/summary`, { params: { month } });
  }

  /** Presupuestos del mes con lo gastado y su nivel de alerta. @author jmedina */
  budgets(month: string) {
    return this.http.get<BudgetStatus[]>(`${API_URL}/budgets`, { params: { month } });
  }

  /** Fija el límite de una categoría de gasto para un mes. @author jmedina */
  createBudget(body: { categoryId: number; month: string; limitAmount: number }) {
    return this.http.post<BudgetStatus>(`${API_URL}/budgets`, body);
  }

  /** Borra un presupuesto. @author jmedina */
  deleteBudget(id: number) {
    return this.http.delete<void>(`${API_URL}/budgets/${id}`);
  }

  /** Metas de ahorro del usuario. @author jmedina */
  goals() {
    return this.http.get<Goal[]>(`${API_URL}/goals`);
  }

  /** Crea una meta de ahorro. @author jmedina */
  createGoal(body: { name: string; targetAmount: number; dueDate: string | null }) {
    return this.http.post<Goal>(`${API_URL}/goals`, body);
  }

  /** Suma un aporte a una meta. @author jmedina */
  contribute(id: number, amount: number) {
    return this.http.post<Goal>(`${API_URL}/goals/${id}/contributions`, { amount });
  }

  /** Borra una meta. @author jmedina */
  deleteGoal(id: number) {
    return this.http.delete<void>(`${API_URL}/goals/${id}`);
  }
}
