import { signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormGroup } from '@angular/forms';
import { PageEvent } from '@angular/material/paginator';
import { Sort } from '@angular/material/sort';
import { Observable, Subject, catchError, debounceTime, of, switchMap } from 'rxjs';
import { Query, errorMessage } from './http-utils';
import { Page } from './models';

/**
 * Gère une liste paginée côté serveur : filtres, tri, page, chargement et erreur.
 * À créer dans un composant : private list = new PagedList((q) => service.search(q)).
 */
export class PagedList<T> {
  readonly items = signal<T[]>([]);
  readonly total = signal(0);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(10);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  private filters: Query = {};
  private sort: string | null = null;
  private readonly requests = new Subject<void>();

  constructor(fetch: (query: Query) => Observable<Page<T>>) {
    this.requests
      .pipe(
        // switchMap annule la requête précédente : seule la dernière réponse compte
        switchMap(() =>
          fetch({
            ...this.filters,
            sort: this.sort,
            page: this.pageIndex(),
            size: this.pageSize(),
          }).pipe(
            catchError((error) => {
              this.error.set(errorMessage(error));
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((page) => this.show(page));
  }

  reload(): void {
    this.loading.set(true);
    this.error.set(null);
    this.requests.next();
  }

  /** Charge la liste, puis la recharge quand le formulaire de filtres change. */
  bind(form: FormGroup): void {
    form.valueChanges
      .pipe(debounceTime(300), takeUntilDestroyed())
      .subscribe(() => this.filter(form.getRawValue()));
    this.filter(form.getRawValue());
  }

  /** Change les filtres et revient à la première page. */
  filter(filters: Query): void {
    this.filters = filters;
    this.pageIndex.set(0);
    this.reload();
  }

  sortBy(sort: Sort): void {
    this.sort = sort.direction ? `${sort.active},${sort.direction}` : null;
    this.pageIndex.set(0);
    this.reload();
  }

  changePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.reload();
  }

  private show(page: Page<T> | null): void {
    // Après la suppression du dernier élément d'une page, on revient à la précédente
    if (page && page.content.length === 0 && page.page > 0) {
      this.pageIndex.set(Math.max(Math.min(page.page, page.totalPages) - 1, 0));
      this.reload();
      return;
    }
    this.loading.set(false);
    this.items.set(page?.content ?? []);
    this.total.set(page?.totalElements ?? 0);
  }
}
