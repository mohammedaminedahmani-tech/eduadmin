import { Component, input } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatPaginator } from '@angular/material/paginator';
import { MatProgressBar } from '@angular/material/progress-bar';
import { PagedList } from '../core/paged-list';

/**
 * Cadre commun des listes : filtres, chargement, erreur, liste vide et pagination.
 * La page fournit le formulaire de classe "filters" et le tableau.
 */
@Component({
  selector: 'app-list-panel',
  imports: [MatButton, MatPaginator, MatProgressBar],
  template: `
    <section class="panel">
      <ng-content select=".filters" />
      <mat-progress-bar
        mode="indeterminate"
        [style.visibility]="list().loading() ? '' : 'hidden'"
      />
      @if (list().error(); as message) {
        <div class="empty" role="alert">
          <p>{{ message }}</p>
          <button matButton="outlined" (click)="list().reload()">Réessayer</button>
        </div>
      } @else {
        <div class="table-scroll"><ng-content /></div>
        @if (!list().loading() && list().items().length === 0) {
          <p class="empty">{{ empty() }}</p>
        }
      }
      <mat-paginator
        [length]="list().total()"
        [pageIndex]="list().pageIndex()"
        [pageSize]="list().pageSize()"
        [pageSizeOptions]="[5, 10, 25, 50]"
        (page)="list().changePage($event)"
      />
    </section>
  `,
})
export class ListPanel {
  readonly list = input.required<PagedList<unknown>>();
  /** Message affiché quand la recherche ne donne rien. */
  readonly empty = input.required<string>();
}
