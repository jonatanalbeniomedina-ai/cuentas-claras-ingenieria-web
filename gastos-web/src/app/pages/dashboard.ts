import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Api } from '../core/api';
import { errorText } from '../core/auth';
import { currentMonth } from '../core/dates';
import { barWidth, levelLabel } from '../core/levels';
import { BudgetStatus, Summary } from '../core/models';

/**
 * Panel del mes: ingresos, gastos, balance, gasto por categoría y alertas de presupuesto.
 *
 * @author jmedina
 */
@Component({
  selector: 'app-dashboard',
  imports: [CurrencyPipe, RouterLink],
  template: `
    <div class="item-head">
      <h1>Panel</h1>
      <div class="field" style="flex: 0 0 170px">
        <label for="month">Mes</label>
        <input id="month" type="month" [value]="month()" (change)="changeMonth($event)" />
      </div>
    </div>

    @if (error()) {
      <div class="error" role="alert">{{ error() }}</div>
    }

    @if (summary(); as s) {
      <div class="grid">
        <div class="card stat">
          <span>Ingresos</span>
          <strong class="pos">{{ s.income | currency: 'COP' : 'symbol-narrow' : '1.0-0' }}</strong>
        </div>
        <div class="card stat">
          <span>Gastos</span>
          <strong class="neg">{{
            s.expenses | currency: 'COP' : 'symbol-narrow' : '1.0-0'
          }}</strong>
        </div>
        <div class="card stat">
          <span>Balance</span>
          <strong [class.pos]="s.balance >= 0" [class.neg]="s.balance < 0">{{
            s.balance | currency: 'COP' : 'symbol-narrow' : '1.0-0'
          }}</strong>
        </div>
      </div>

      <section class="card">
        <h2>En qué se va el dinero</h2>
        @if (s.expensesByCategory.length === 0) {
          <p class="empty">
            Aún no hay gastos este mes. <a routerLink="/movimientos">Registra el primero</a>.
          </p>
        }
        @for (c of s.expensesByCategory; track c.categoryName) {
          <div style="margin-bottom: 0.7rem">
            <div class="item-head" style="margin-bottom: 0.15rem">
              <span>{{ c.categoryName }}</span>
              <strong>{{ c.total | currency: 'COP' : 'symbol-narrow' : '1.0-0' }}</strong>
            </div>
            <div
              class="bar"
              role="img"
              [attr.aria-label]="c.categoryName + ' ' + share(c.total) + '%'"
            >
              <div [style.width.%]="share(c.total)"></div>
            </div>
          </div>
        }
      </section>
    }

    <section class="card">
      <h2>Presupuestos del mes</h2>
      @if (budgets().length === 0) {
        <p class="empty">
          No has fijado presupuestos. <a routerLink="/presupuestos">Crea uno</a> para recibir
          alertas.
        </p>
      }
      @for (b of budgets(); track b.id) {
        <div style="margin-bottom: 0.8rem">
          <div class="item-head" style="margin-bottom: 0.2rem">
            <span>{{ b.categoryName }}</span>
            <span class="badge" [class]="b.level">{{ label(b.level) }}</span>
          </div>
          <div class="bar" [class]="b.level">
            <div [style.width.%]="width(b.percentage)"></div>
          </div>
          <small class="muted"
            >{{ b.spent | currency: 'COP' : 'symbol-narrow' : '1.0-0' }} de
            {{ b.limitAmount | currency: 'COP' : 'symbol-narrow' : '1.0-0' }} ({{
              b.percentage
            }}%)</small
          >
        </div>
      }
    </section>
  `,
})
export class Dashboard implements OnInit {
  private readonly api = inject(Api);

  protected readonly month = signal(currentMonth());
  protected readonly summary = signal<Summary | null>(null);
  protected readonly budgets = signal<BudgetStatus[]>([]);
  protected readonly error = signal('');
  private readonly maxTotal = computed(() =>
    Math.max(1, ...(this.summary()?.expensesByCategory.map((c) => c.total) ?? [1])),
  );

  protected readonly label = levelLabel;
  protected readonly width = barWidth;

  /** Carga los datos del mes al abrir la pantalla. @author jmedina */
  ngOnInit(): void {
    this.load();
  }

  /** Cambia el mes y recarga. @author jmedina */
  protected changeMonth(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    if (value) {
      this.month.set(value);
      this.load();
    }
  }

  /** Porcentaje del gasto de una categoría respecto a la mayor, para el largo de la barra. @author jmedina */
  protected share(total: number): number {
    return Math.round((total * 100) / this.maxTotal());
  }

  private load(): void {
    this.error.set('');
    forkJoin({ s: this.api.summary(this.month()), b: this.api.budgets(this.month()) }).subscribe({
      next: ({ s, b }) => {
        this.summary.set(s);
        this.budgets.set(b);
      },
      error: (e) => this.error.set(errorText(e)),
    });
  }
}
