import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { EventStats, EventSummary, IntegrationLogEntry, Order, PaymentAccepted, Reservation, Seat } from './api.models';
import { API_URL } from './config';

@Injectable({ providedIn: 'root' })
export class TicketApiService {
  private readonly http = inject(HttpClient);

  events(): Observable<EventSummary[]> { return this.http.get<EventSummary[]>(`${API_URL}/events`); }
  event(id: number): Observable<EventSummary> { return this.http.get<EventSummary>(`${API_URL}/events/${id}`); }
  seats(eventId: number): Observable<Seat[]> { return this.http.get<Seat[]>(`${API_URL}/events/${eventId}/seats`); }

  reserve(eventId: number, customerRef: string, seatIds: number[]): Observable<Reservation> {
    return this.http.post<Reservation>(`${API_URL}/events/${eventId}/reservations`, { customerRef, seatIds });
  }

  pay(orderId: number): Observable<PaymentAccepted> {
    return this.http.post<PaymentAccepted>(`${API_URL}/orders/${orderId}/payment`, {});
  }

  order(orderId: number): Observable<Order> { return this.http.get<Order>(`${API_URL}/orders/${orderId}`); }

  stats(eventId: number): Observable<EventStats> { return this.http.get<EventStats>(`${API_URL}/admin/events/${eventId}/stats`); }

  integrationLog(limit = 50): Observable<IntegrationLogEntry[]> {
    return this.http.get<IntegrationLogEntry[]>(`${API_URL}/admin/integration-log`, { params: { limit } });
  }
}

export function problemDetail(error: unknown, fallback: string): string {
  const detail = (error as { error?: { detail?: string } })?.error?.detail;
  return detail ?? fallback;
}
