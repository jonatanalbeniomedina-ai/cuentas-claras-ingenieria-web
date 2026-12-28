import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Api } from '../core/api';
import { errorText } from '../core/auth';
import { barWidth } from '../core/levels';
import { Goal } from '../core/models';

/**
 * Metas de ahorro: se crean con un objetivo y se les suman aportes.
 *
 * @author jmedina
 */
@Component({
  selector: 'app-goals',
  imports: [CurrencyPipe, ReactiveFormsModule],
  template: `
    <h1>Metas de ahorro</h1>

    <section class="card">
      <h2>Nueva meta</h2>
      <form [formGroup]="form" (ngSubmit)="save()" novalidate>
        <div class="row">
          <div class="field" style="flex-basis: 220px">
            <label for="name">Nombre</label>
            <input id="name" type="text" maxlength="100" formControlName="name" />
            @if (form.controls.name.touched && form.controls.name.invalid) {
              <span class="hint">Ponle un nombre a la meta.</span>
            }
          </div>
          <div class="field">
            <label for="target">Objetivo (COP)</label>
            <input
              id="target"
              type="number"
              step="0.01"
              min="0.01"
              formControlName="targetAmount"
            />
            @if (form.controls.targetAmount.touched && form.controls.targetAmount.invalid) {
              <span class="hint">El objetivo debe ser mayor que cero.</span>
            }
          </div>
          <div class="field">
            <label for="due">Fecha límite (opcional)</label>
            <input id="due" type="date" formControlName="dueDate" />
          </div>
          <button class="btn" type="submit" [disabled]="busy()">Crear</button>
        </div>
        @if (error()) {
          <div class="error" role="alert">{{ error() }}</div>
        }
      </form>
    </section>

    @if (goals().length === 0) {
      <p class="empty">Aún no tienes metas. Crea la primera arriba.</p>
    }
    @for (g of goals(); track g.id) {
      <section class="card">
        <div class="item-head">
          <strong>{{ g.name }}</strong>
          <span>
            @if (g.completed) {
              <span class="badge OK">¡Meta cumplida!</span>
            }
            <button class="btn-link" type="button" (click)="remove(g)">Borrar</button>
          </span>
        </div>
        <div class="bar" role="img" [attr.aria-label]="'Avance ' + g.progressPercent + '%'">
          <div [style.width.%]="width(g.progressPercent)"></div>
        </div>
        <p class="muted" style="margin: 0.3rem 0 0.7rem">
          {{ g.savedAmount | currency: 'COP' : 'symbol-narrow' : '1.0-0' }} de
          {{ g.targetAmount | currency: 'COP' : 'symbol-narrow' : '1.0-0' }} ({{
            g.progressPercent
          }}%)
          @if (g.dueDate) {
            · hasta {{ g.dueDate }}
          }
        </p>
        <div class="row">
          <div class="field" style="flex-basis: 180px">
            <label [for]="'a' + g.id">Aporte (COP)</label>
            <input [id]="'a' + g.id" type="number" step="0.01" min="0.01" #amount />
          </div>
          <button class="btn" type="button" (click)="contribute(g, amount)">Aportar</button>
        </div>
      </section>
    }
  `,
})
export class Goals implements OnInit {
  private readonly api = inject(Api);
  private readonly fb = inject(FormBuilder);

  protected readonly goals = signal<Goal[]>([]);
  protected readonly error = signal('');
  protected readonly busy = signal(false);
  protected readonly width = barWidth;

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    targetAmount: this.fb.control<number | null>(null, [Validators.required, Validators.min(0.01)]),
    dueDate: [''],
  });

  /** Carga las metas al abrir la pantalla. @author jmedina */
  ngOnInit(): void {
    this.load();
  }

  /** Valida y crea la meta. @author jmedina */
  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set('');
    const v = this.form.getRawValue();
    this.api
      .createGoal({
        name: v.name.trim(),
        targetAmount: Number(v.targetAmount),
        dueDate: v.dueDate || null,
      })
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.form.reset({ name: '', targetAmount: null, dueDate: '' });
          this.load();
        },
        error: (e) => {
          this.error.set(errorText(e));
          this.busy.set(false);
        },
      });
  }

  /** Suma el aporte escrito en el campo de la meta; ignora valores vacíos o no positivos. @author jmedina */
  protected contribute(goal: Goal, input: HTMLInputElement): void {
    const amount = Number(input.value);
    if (!(amount > 0)) {
      this.error.set('Escribe un aporte mayor que cero.');
      return;
    }
    this.error.set('');
    this.api.contribute(goal.id, amount).subscribe({
      next: (updated) => {
        input.value = '';
        this.goals.update((list) => list.map((g) => (g.id === updated.id ? updated : g)));
      },
      error: (e) => this.error.set(errorText(e)),
    });
  }

  /** Borra una meta y recarga. @author jmedina */
  protected remove(goal: Goal): void {
    this.api.deleteGoal(goal.id).subscribe({
      next: () => this.load(),
      error: (e) => this.error.set(errorText(e)),
    });
  }

  private load(): void {
    this.api.goals().subscribe({
      next: (list) => this.goals.set(list),
      error: (e) => this.error.set(errorText(e)),
    });
  }
}
