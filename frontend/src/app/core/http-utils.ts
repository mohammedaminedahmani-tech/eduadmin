import { HttpErrorResponse, HttpParams } from '@angular/common/http';
import { ApiError } from './models';

/** Valeurs de filtres, de tri et de pagination envoyées dans l'URL. */
export type Query = Record<string, string | number | boolean | null | undefined>;

/** Construit les paramètres d'URL en ignorant les filtres vides. */
export function toParams(query: Query): HttpParams {
  let params = new HttpParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== null && value !== undefined && value !== '') {
      params = params.set(key, value);
    }
  }
  return params;
}

/** Message compréhensible pour l'utilisateur, à partir d'une erreur HTTP. */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'Le serveur est injoignable. Vérifiez que le backend est démarré.';
    }
    const body = error.error as ApiError | null;
    if (body?.message) {
      return body.message;
    }
  }
  return 'Une erreur est survenue, veuillez réessayer.';
}

/** Erreurs par champ renvoyées par le backend pour un formulaire invalide. */
export function fieldErrors(error: unknown): Record<string, string> {
  return (error instanceof HttpErrorResponse && (error.error as ApiError | null)?.fields) || {};
}

/** Date du jour au format des champs date (AAAA-MM-JJ), à l'heure locale. */
export function today(): string {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}
