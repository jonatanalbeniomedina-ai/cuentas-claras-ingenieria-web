import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Api } from '../core/api';
import { errorText } from '../core/auth';
import { currentMonth } from '../core/dates';
import { barWidth, levelLabel } from '../core/levels';
import { BudgetStatus, Category } from '../core/models';

/**
 * Presupuestos por categoría de gasto y mes, con barra de avance y nivel de alerta.
 *
 * @author jmedina
 */
@Component({
  selector: 'app-budgets',
  imports: [CurrencyPipe, ReactiveFormsModule],
  template: `
    <h1>Presupuestos</h1>

    <section class="card">
      <h2>Nuevo presupuesto</h2>
      <form [formGroup]="form" (ngSubmit)="save()" novalidate>
        <div class="row">
          <div class="field">
            <label for="cat">Categoría de gasto</label>
            <select id="cat" formControlName="categoryId">
              @for (c of categories(); track c.id) {
                <option [value]="c.id">{{ c.name }}</option>
              }
            </select>
          </div>
          <div class="field">
            <label for="limit">Límite mensual (COP)</label>
            <input id="limit" type="number" step="0.01" min="0.01" formControlName="limitAmount" />
            @if (form.controls.limitAmount.touched && form.controls.limitAmount.invalid) {
              <span class="hint">El límite debe ser mayor que cero.</span>
            }
          </div>
          <button class="btn" type="submit" [disabled]="busy()">Guardar</button>
        </div>
        <p class="muted" style="margin: 0.5rem 0 0">Se aplica al mes que elijas abajo.</p>
        @if (error()) {
          <div class="error" role="alert">{{ error() }}</div>
        }
      </form>
    </section>

    <section class="card">
      <div class="item-head">
        <h2>Presupuestos del mes</h2>
        <div class="field" style="flex: 0 0 170px">
          <label for="month">Mes</label>
          <input id="month" type="month" [value]="month()" (change)="changeMonth($event)" />
        </div>
      </div>
      @if (items().length === 0) {
        <p class="empty">No hay presupuestos para este mes.</p>
      }
      @for (b of items(); track b.id) {
        <div style="margin-bottom: 1rem">
          <div class="item-head" style="margin-bottom: 0.2rem">
            <strong>{{ b.categoryName }}</strong>
            <span>
              <span class="badge" [class]="b.level">{{ label(b.level) }}</span>
              <button class="btn-link" type="button" (click)="remove(b)">Borrar</button>
            </span>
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
export class Budgets implements OnInit {
  private readonly api = inject(Api);
  private readonly fb = inject(FormBuilder);

  protected readonly month = signal(currentMonth());
  protected readonly categories = signal<Category[]>([]);
  protected readonly items = signal<BudgetStatus[]>([]);
  protected readonly error = signal('');
  protected readonly busy = signal(false);
  protected readonly label = levelLabel;
  protected readonly width = barWidth;

  protected readonly form = this.fb.nonNullable.group({
    categoryId: [0, Validators.min(1)],
    limitAmount: this.fb.control<number | null>(null, [Validators.required, Validators.min(0.01)]),
  });

  /** Carga las categorías de gasto y los presupuestos del mes. @author jmedina */
  ngOnInit(): void {
    this.api.categories('EXPENSE').subscribe({
      next: (list) => {
        this.categories.set(list);
        this.form.controls.categoryId.setValue(list[0]?.id ?? 0);
      },
      error: (e) => this.error.set(errorText(e)),
    });
    this.load();
  }

  /** Cambia el mes que se consulta y al que se aplica el presupuesto nuevo. @author jmedina */
  protected changeMonth(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    if (value) {
      this.month.set(value);
      this.load();
    }
  }

  /** Valida y crea el presupuesto del mes elegido. @author jmedina */
  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set('');
    const v = this.form.getRawValue();
    this.api
      .createBudget({
        categoryId: Number(v.categoryId),
        month: this.month(),
        limitAmount: Number(v.limitAmount),
      })
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.load();
        },
        error: (e) => {
          this.error.set(errorText(e));
          this.busy.set(false);
        },
      });
  }

  /** Borra un presupuesto y recarga. @author jmedina */
  protected remove(b: BudgetStatus): void {
    this.api.deleteBudget(b.id).subscribe({
      next: () => this.load(),
      error: (e) => this.error.set(errorText(e)),
    });
  }

  private load(): void {
    this.api.budgets(this.month()).subscribe({
      next: (list) => this.items.set(list),
      error: (e) => this.error.set(errorText(e)),
    });
  }
}
