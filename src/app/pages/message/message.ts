import { Component, input } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { RouterLink } from '@angular/router';

/** Page simple avec un message : accès refusé ou page introuvable. */
@Component({
  selector: 'app-message',
  imports: [MatButton, MatIcon, RouterLink],
  template: `
    <mat-icon>{{ icon() }}</mat-icon>
    <h1>{{ heading() }}</h1>
    <p>{{ text() }}</p>
    <a matButton="filled" routerLink="/">Retour à l'accueil</a>
  `,
  styles: `
    :host {
      display: block;
      padding: 60px 16px;
      text-align: center;
      color: #64748b;
    }
    mat-icon {
      width: 64px;
      height: 64px;
      font-size: 64px;
    }
    h1 {
      color: #1f2937;
    }
    p {
      margin-bottom: 24px;
    }
  `,
})
export class Message {
  // Remplis par les "data" de la route
  readonly icon = input('');
  readonly heading = input('');
  readonly text = input('');
}
