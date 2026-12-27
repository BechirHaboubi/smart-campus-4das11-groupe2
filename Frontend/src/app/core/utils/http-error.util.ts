import { HttpErrorResponse } from '@angular/common/http';

export function extractApiError(err: unknown, fallback = 'Une erreur est survenue.'): string {
  if (err instanceof HttpErrorResponse) {
    const body = err.error;
    if (body && typeof body === 'object') {
      const record = body as Record<string, unknown>;
      if (typeof record['detail'] === 'string' && record['detail'].trim()) {
        return `${record['detail']} (HTTP ${err.status})`;
      }
      if (typeof record['message'] === 'string' && record['message'].trim()) {
        return `${record['message']} (HTTP ${err.status})`;
      }
      if (typeof record['error'] === 'string' && record['error'].trim()) {
        return `${record['error']} (HTTP ${err.status})`;
      }
    }
    if (typeof body === 'string' && body.trim() && body.length < 220) {
      return `${body} (HTTP ${err.status})`;
    }
    return `Erreur HTTP ${err.status || 'réseau'} : ${err.statusText || fallback}`;
  }
  return fallback;
}

export function normalizeDateTimeInput(value: string): string {
  if (!value) {
    return value;
  }
  // HTML datetime-local gives yyyy-MM-ddTHH:mm; Spring LocalDateTime accepts seconds cleanly
  return value.length === 16 ? `${value}:00` : value;
}
