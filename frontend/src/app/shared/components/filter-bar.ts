import { ChangeDetectionStrategy, Component, effect, input, output, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatFormField, MatLabel, MatPrefix } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatOption, MatSelect } from '@angular/material/select';
import { MatSlideToggle } from '@angular/material/slide-toggle';

type Cell = string | number | boolean | null | undefined;

/** One control of the filter bar. Every filter is optional: an empty control matches every row. */
export type FilterField<T> =
  | { kind: 'search'; label: string; text: (row: T) => Cell[] }
  | { kind: 'select'; label: string; options: { value: Cell; label: string }[]; value: (row: T) => Cell }
  | { kind: 'range'; label: string; value: (row: T) => number | null | undefined }
  | { kind: 'dateRange'; label: string; value: (row: T) => string | null | undefined }
  | { kind: 'toggle'; label: string; test: (row: T) => boolean };

type FieldValue = string | { min?: string; max?: string } | boolean | Cell;

/** Search box + filters above a list. Emits a predicate that the list applies to its rows. */
@Component({
  selector: 'app-filter-bar',
  imports: [MatFormField, MatLabel, MatPrefix, MatInput, MatSelect, MatOption, MatIcon, MatSlideToggle, MatButton],
  template: `
    <div class="filter-bar" role="search">
      @for (field of fields(); track $index; let i = $index) {
        @switch (field.kind) {
          @case ('search') {
            <mat-form-field class="search" subscriptSizing="dynamic">
              <mat-icon matPrefix>search</mat-icon>
              <mat-label>{{ field.label }}</mat-label>
              <input matInput type="search" [value]="text(i)" (input)="set(i, $any($event.target).value)" />
            </mat-form-field>
          }
          @case ('select') {
            <mat-form-field subscriptSizing="dynamic">
              <mat-label>{{ field.label }}</mat-label>
              <mat-select [value]="values()[i] ?? null" (valueChange)="set(i, $event)">
                <mat-option [value]="null">All</mat-option>
                @for (option of $any(field).options; track option.label) {
                  <mat-option [value]="option.value">{{ option.label }}</mat-option>
                }
              </mat-select>
            </mat-form-field>
          }
          @case ('range') {
            <mat-form-field class="narrow" subscriptSizing="dynamic">
              <mat-label>{{ field.label }} min</mat-label>
              <input matInput type="number" [value]="bound(i, 'min')" (input)="setBound(i, 'min', $any($event.target).value)" />
            </mat-form-field>
            <mat-form-field class="narrow" subscriptSizing="dynamic">
              <mat-label>{{ field.label }} max</mat-label>
              <input matInput type="number" [value]="bound(i, 'max')" (input)="setBound(i, 'max', $any($event.target).value)" />
            </mat-form-field>
          }
          @case ('dateRange') {
            <mat-form-field class="narrow" subscriptSizing="dynamic">
              <mat-label>{{ field.label }} from</mat-label>
              <input matInput type="date" [value]="bound(i, 'min')" (change)="setBound(i, 'min', $any($event.target).value)" />
            </mat-form-field>
            <mat-form-field class="narrow" subscriptSizing="dynamic">
              <mat-label>{{ field.label }} to</mat-label>
              <input matInput type="date" [value]="bound(i, 'max')" (change)="setBound(i, 'max', $any($event.target).value)" />
            </mat-form-field>
          }
          @case ('toggle') {
            <mat-slide-toggle [checked]="values()[i] === true" (change)="set(i, $event.checked)">
              {{ field.label }}
            </mat-slide-toggle>
          }
        }
      }
      @if (active()) {
        <button mat-button type="button" (click)="clear()"><mat-icon>filter_alt_off</mat-icon> Clear</button>
      }
    </div>
  `,
  styles: `
    .filter-bar {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 8px 12px;
      margin-bottom: 16px;
    }
    .search {
      flex: 1 1 240px;
      min-width: 200px;
    }
    mat-form-field {
      flex: 0 1 180px;
    }
    .narrow {
      flex: 0 1 140px;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FilterBar<T> {
  readonly fields = input.required<FilterField<T>[]>();
  /** Emitted whenever a control changes. */
  readonly predicate = output<(row: T) => boolean>();

  protected readonly values = signal<Record<number, FieldValue>>({});
  protected readonly active = signal(false);

  constructor() {
    // Options can arrive after the data is loaded: re-emit the current predicate.
    effect(() => {
      this.fields();
      this.emit();
    });
  }

  protected text(i: number): string {
    return (this.values()[i] as string) ?? '';
  }

  protected bound(i: number, side: 'min' | 'max'): string {
    const v = this.values()[i] as { min?: string; max?: string } | undefined;
    return v?.[side] ?? '';
  }

  protected set(i: number, value: FieldValue): void {
    this.values.update((m) => ({ ...m, [i]: value }));
    this.emit();
  }

  protected setBound(i: number, side: 'min' | 'max', value: string): void {
    const current = (this.values()[i] as { min?: string; max?: string } | undefined) ?? {};
    this.set(i, { ...current, [side]: value });
  }

  protected clear(): void {
    this.values.set({});
    this.emit();
  }

  private emit(): void {
    const fields = this.fields();
    const values = this.values();
    this.active.set(Object.values(values).some((v) => !isEmpty(v)));
    this.predicate.emit((row: T) => fields.every((field, i) => matches(field, values[i], row)));
  }
}

function isEmpty(v: FieldValue): boolean {
  if (v === null || v === undefined || v === '' || v === false) return true;
  if (typeof v === 'object') return !v.min && !v.max;
  return false;
}

function matches<T>(field: FilterField<T>, v: FieldValue, row: T): boolean {
  if (isEmpty(v)) return true;
  switch (field.kind) {
    case 'search': {
      const needle = String(v).trim().toLowerCase();
      return field.text(row).some((cell) => String(cell ?? '').toLowerCase().includes(needle));
    }
    case 'select':
      return field.value(row) === v;
    case 'toggle':
      return field.test(row);
    case 'range': {
      const { min, max } = v as { min?: string; max?: string };
      const n = field.value(row);
      if (n === null || n === undefined) return false;
      return (!min || n >= Number(min)) && (!max || n <= Number(max));
    }
    case 'dateRange': {
      const { min, max } = v as { min?: string; max?: string };
      const d = field.value(row);
      if (!d) return false;
      const day = d.slice(0, 10);
      return (!min || day >= min) && (!max || day <= max);
    }
  }
}
