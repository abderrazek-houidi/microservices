import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { Router, RouterLink } from '@angular/router';
import { BehaviorSubject, switchMap } from 'rxjs';
import { loadState } from '../../core/api/load-state';
import { Stock } from '../../core/models/stock.model';
import { StockService } from '../../core/services/stock.service';
import { AsyncState } from '../../shared/components/async-state';
import { DataTable, TableAction, TableColumn } from '../../shared/components/data-table';
import { EmptyState } from '../../shared/components/empty-state';
import { FilterBar, FilterField } from '../../shared/components/filter-bar';
import { PageHeader } from '../../shared/components/page-header';
import { ConfirmService } from '../../shared/dialogs/confirm.service';

@Component({
  selector: 'app-stock-list',
  imports: [FilterBar, PageHeader, AsyncState, DataTable, EmptyState, MatButton, MatIcon, RouterLink],
  template: `
    <app-page-header title="Stocks">
      <a mat-flat-button routerLink="new"><mat-icon>add</mat-icon> New stock</a>
    </app-page-header>
    <app-async-state [state]="state()" (retry)="reload()">
      @if (state().data; as stocks) {
        @if (stocks.length) {
          <app-filter-bar [fields]="filterFields()" (predicate)="filter.set($event)" />
          @let rows = filtered(stocks);
          <app-data-table
            [rows]="rows"
            [columns]="columns"
            [actions]="actions"
            (rowClick)="open($event)"
          />
          @if (!rows.length) {
            <app-empty-state message="Nothing matches these filters." />
          }
        } @else {
          <app-empty-state message="No stocks yet." />
        }
      }
    </app-async-state>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export default class StockList {
  private readonly api = inject(StockService);
  private readonly router = inject(Router);
  private readonly confirm = inject(ConfirmService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly reload$ = new BehaviorSubject<void>(undefined);

  protected readonly state = toSignal(
    this.reload$.pipe(switchMap(() => loadState(this.api.list()))),
    { requireSync: true },
  );

  /** Search box and filters (applied in the browser to the loaded rows). */
  protected readonly filter = signal<(row: Stock) => boolean>(() => true);
  protected readonly filterFields = computed((): FilterField<Stock>[] => [
    { kind: 'search', label: 'Search label', text: (s) => [s.libelleStock] },
    { kind: 'range', label: 'Quantity', value: (s) => s.qte },
    { kind: 'toggle', label: 'Below minimum only', test: (s) => s.qte < s.qteMin },
  ]);

  protected filtered(rows: Stock[]): Stock[] {
    return rows.filter(this.filter());
  }

  protected readonly columns: TableColumn<Stock>[] = [
    { key: 'id', header: 'ID', value: (s) => s.idStock },
    { key: 'libelle', header: 'Label', value: (s) => s.libelleStock },
    { key: 'qte', header: 'Quantity', value: (s) => s.qte },
    { key: 'qteMin', header: 'Min. quantity', value: (s) => s.qteMin },
    { key: 'low', header: 'Below minimum', value: (s) => s.qte < s.qteMin, type: 'boolean' },
  ];

  protected readonly actions: TableAction<Stock>[] = [
    {
      icon: 'edit',
      label: 'Edit',
      run: (s) => void this.router.navigate(['/stocks', s.idStock, 'edit']),
    },
    { icon: 'delete', label: 'Delete', warn: true, run: (s) => this.remove(s) },
  ];

  protected reload(): void {
    this.reload$.next();
  }

  protected open(stock: Stock): void {
    void this.router.navigate(['/stocks', stock.idStock]);
  }

  private remove(stock: Stock): void {
    this.confirm
      .confirmAndRun(
        { title: 'Delete stock', message: `Delete stock "${stock.libelleStock}"?` },
        () => this.api.delete(stock.idStock),
        'Stock deleted',
      )
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.reload());
  }
}
