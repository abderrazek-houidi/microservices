import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { Router, RouterLink } from '@angular/router';
import { BehaviorSubject, switchMap } from 'rxjs';
import { loadState } from '../../core/api/load-state';
import { Fournisseur } from '../../core/models/fournisseur.model';
import { FournisseurService } from '../../core/services/fournisseur.service';
import { AsyncState } from '../../shared/components/async-state';
import { DataTable, TableAction, TableColumn } from '../../shared/components/data-table';
import { EmptyState } from '../../shared/components/empty-state';
import { FilterBar, FilterField } from '../../shared/components/filter-bar';
import { PageHeader } from '../../shared/components/page-header';
import { ConfirmService } from '../../shared/dialogs/confirm.service';

@Component({
  selector: 'app-fournisseur-list',
  imports: [FilterBar, PageHeader, AsyncState, DataTable, EmptyState, MatButton, MatIcon, RouterLink],
  template: `
    <app-page-header title="Suppliers">
      <a mat-flat-button routerLink="new"><mat-icon>add</mat-icon> New supplier</a>
    </app-page-header>
    <app-async-state [state]="state()" (retry)="reload()">
      @if (state().data; as fournisseurs) {
        @if (fournisseurs.length) {
          <app-filter-bar [fields]="filterFields()" (predicate)="filter.set($event)" />
          @let rows = filtered(fournisseurs);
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
          <app-empty-state message="No suppliers yet." />
        }
      }
    </app-async-state>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export default class FournisseurList {
  private readonly api = inject(FournisseurService);
  private readonly router = inject(Router);
  private readonly confirm = inject(ConfirmService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly reload$ = new BehaviorSubject<void>(undefined);

  protected readonly state = toSignal(
    this.reload$.pipe(switchMap(() => loadState(this.api.list()))),
    { requireSync: true },
  );

  /** Search box and filters (applied in the browser to the loaded rows). */
  protected readonly filter = signal<(row: Fournisseur) => boolean>(() => true);
  protected readonly filterFields = computed((): FilterField<Fournisseur>[] => [
    { kind: 'search', label: 'Search code or name', text: (f) => [f.code, f.libelle] },
    {
      kind: 'select',
      label: 'Category',
      options: [{ value: 'ORDINAIRE', label: 'Ordinaire' }, { value: 'CONVENTIONNE', label: 'Conventionné' }],
      value: (f) => f.categorieFournisseur,
    },
  ]);

  protected filtered(rows: Fournisseur[]): Fournisseur[] {
    return rows.filter(this.filter());
  }

  protected readonly columns: TableColumn<Fournisseur>[] = [
    { key: 'id', header: 'ID', value: (f) => f.idFournisseur },
    { key: 'code', header: 'Code', value: (f) => f.code },
    { key: 'libelle', header: 'Name', value: (f) => f.libelle },
    { key: 'categorie', header: 'Category', value: (f) => f.categorieFournisseur },
    { key: 'secteurs', header: 'Sectors', value: (f) => f.secteurActiviteIds.length },
  ];

  protected readonly actions: TableAction<Fournisseur>[] = [
    {
      icon: 'edit',
      label: 'Edit',
      run: (f) => void this.router.navigate(['/fournisseurs', f.idFournisseur, 'edit']),
    },
    { icon: 'delete', label: 'Delete', warn: true, run: (f) => this.remove(f) },
  ];

  protected reload(): void {
    this.reload$.next();
  }

  protected open(fournisseur: Fournisseur): void {
    void this.router.navigate(['/fournisseurs', fournisseur.idFournisseur]);
  }

  private remove(fournisseur: Fournisseur): void {
    this.confirm
      .confirmAndRun(
        { title: 'Delete supplier', message: `Delete supplier "${fournisseur.libelle}"?` },
        () => this.api.delete(fournisseur.idFournisseur),
        'Supplier deleted',
      )
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.reload());
  }
}
