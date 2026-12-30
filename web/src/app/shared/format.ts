import { HttpErrorResponse } from '@angular/common/http';

/** Message compréhensible pour l'utilisateur, sans détail technique. */
export function httpMessage(error: HttpErrorResponse): string {
  switch (error.status) {
    case 0: return 'Serveur injoignable.';
    case 400: return 'Demande invalide.';
    case 401: return 'Session expirée : reconnectez-vous.';
    case 403: return "Vous n'avez pas le droit de faire cette action.";
    case 404: return 'Élément introuvable.';
    case 429: return 'Trop de questions en peu de temps : patientez une minute.';
    case 503: return "L'assistant est momentanément indisponible.";
    default: return 'Une erreur est survenue.';
  }
}
