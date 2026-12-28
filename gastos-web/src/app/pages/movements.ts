import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Api } from '../core/api';
import { errorText } from '../core/auth';
import { currentMonth, todayIso } from '../core/dates';
import { Category, Movement, MovementType } from '../core/models';

/**
 * Registro y consulta de movimientos (gastos e ingresos) con filtro por mes.
 *
 * @author jmedina
 */
@Component({
  selector: 'app-movements',
  imports: [CurrencyPipe, ReactiveFormsModule],
  template: `
    <h1>Movimientos</h1>

    <section class="card">
      <h2>Nuevo movimiento</h2>
      <form [formGroup]="form" (ngSubmit)="save()" novalidate>
        <div class="row">
          <div class="field">
            <label for="type">Tipo</label>
            <select id="type" [value]="type()" (change)="changeType($event)">
              <option value="EXPENSE">Gasto</option>
              <option value="INCOME">Ingreso</option>
            </select>
          </div>
          <div class="field">
            <label for="cat">Categoría</label>
            <select id="cat" formControlName="categoryId">
              @for (c of options(); track c.id) {
                <option [value]="c.id">{{ c.name }}</option>
              }
            </select>
          </div>
          <div class="field">
            <label for="amount">Monto (COP)</label>
            <input id="amount" type="number" step="0.01" min="0.01" formControlName="amount" />
            @if (form.controls.amount.touched && form.controls.amount.invalid) {
              <span class="hint">El monto debe ser mayor que cero.</span>
            }
          </div>
          <div class="field">
            <label for="date">Fecha</label>
            <input id="date" type="date" formControlName="occurredOn" />
          </div>
          <div class="field" style="flex-basis: 240px">
            <label for="desc">Descripción (opcional)</label>
            <input id="desc" type="text" maxlength="200" formControlName="description" />
          </div>
          <button class="btn" type="submit" [disabled]="busy()">Guardar</button>
        </div>
        @if (error()) {
          <div class="error" role="alert">{{ error() }}</div>
        }
      </form>
    </section>

    <section class="card">
      <div class="item-head">
        <h2>Movimientos del mes</h2>
        <div class="field" style="flex: 0 0 170px">
          <label for="month">Mes</label>
          <input id="month" type="month" [value]="month()" (change)="changeMonth($event)" />
        </div>
      </div>
      @if (items().length === 0) {
        <p class="empty">No hay movimientos en este mes.</p>
      } @else {
        <table>
          <thead>
            <tr>
              <th>Fecha</th>
              <th>Categoría</th>
              <th>Descripción</th>
              <th class="num">Monto</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            @for (m of items(); track m.id) {
              <tr>
                <td>{{ m.occurredOn }}</td>
                <td>{{ m.categoryName }}</td>
                <td>{{ m.description }}</td>
                <td
                  class="num"
                  [class.pos]="m.type === 'INCOME'"
                  [class.neg]="m.type === 'EXPENSE'"
                >
                  {{ m.type === 'EXPENSE' ? '-' : '+'
                  }}{{ m.amount | currency: 'COP' : 'symbol-narrow' : '1.0-0' }}
                </td>
                <td class="num">
                  <button class="btn-link" type="button" (click)="remove(m)">Borrar</button>
                </td>
              </tr>
            }
          </tbody>
        </table>
      }
    </section>
  `,
})
export class Movements implements OnInit {
  private readonly api = inject(Api);
  private readonly fb = inject(FormBuilder);

  protected readonly type = signal<MovementType>('EXPENSE');
  protected readonly month = signal(currentMonth());
  protected readonly categories = signal<Category[]>([]);
  protected readonly items = signal<Movement[]>([]);
  protected readonly error = signal('');
  protected readonly busy = signal(false);
  protected readonly options = computed(() =>
    this.categories().filter((c) => c.type === this.type()),
  );

  protected readonly form = this.fb.nonNullable.group({
    categoryId: [0, Validators.min(1)],
    amount: this.fb.control<number | null>(null, [Validators.required, Validators.min(0.01)]),
    occurredOn: [todayIso(), Validators.required],
    description: [''],
  });

  /** Carga las categorías y los movimientos del mes. @author jmedina */
  ngOnInit(): void {
    this.api.categories().subscribe({
      next: (list) => {
        this.categories.set(list);
        this.selectFirstCategory();
      },
      error: (e) => this.error.set(errorText(e)),
    });
    this.loadItems();
  }

  /** Cambia entre gasto e ingreso y ajusta las categorías disponibles. @author jmedina */
  protected changeType(event: Event): void {
    this.type.set((event.target as HTMLSelectElement).value as MovementType);
    this.selectFirstCategory();
  }

  /** Cambia el mes del listado. @author jmedina */
  protected changeMonth(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    if (value) {
      this.month.set(value);
      this.loadItems();
    }
  }

  /** Valida y guarda el movimiento; si sale bien, recarga el listado. @author jmedina */
  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set('');
    const v = this.form.getRawValue();
    this.api
      .createMovement({
        categoryId: Number(v.categoryId),
        amount: Number(v.amount),
        occurredOn: v.occurredOn,
        description: v.description.trim() || null,
      })
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.form.patchValue({ amount: null, description: '' });
          this.form.controls.amount.markAsUntouched();
          this.loadItems();
        },
        error: (e) => {
          this.error.set(errorText(e));
          this.busy.set(false);
        },
      });
  }

  /** Borra un movimiento y recarga. @author jmedina */
  protected remove(m: Movement): void {
    this.api.deleteMovement(m.id).subscribe({
      next: () => this.loadItems(),
      error: (e) => this.error.set(errorText(e)),
    });
  }

  private selectFirstCategory(): void {
    const first = this.options()[0];
    this.form.controls.categoryId.setValue(first ? first.id : 0);
  }

  private loadItems(): void {
    this.api.movements({ month: this.month() }).subscribe({
      next: (list) => this.items.set(list),
      error: (e) => this.error.set(errorText(e)),
    });
  }
}
