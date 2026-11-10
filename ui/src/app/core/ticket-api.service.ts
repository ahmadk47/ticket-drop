import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { EventStats, EventSummary, IntegrationLogEntry, Order, Reservation, Seat } from './api.models';
import { API_URL } from './config';

/** Facade over the backend REST API. */
@Injectable({ providedIn: 'root' })
export class TicketApiService {
  private readonly http = inject(HttpClient);

  events(): Observable<EventSummary[]> { return this.http.get<EventSummary[]>(`${API_URL}/events`); }
  event(id: number): Observable<EventSummary> { return this.http.get<EventSummary>(`${API_URL}/events/${id}`); }
  seats(eventId: number): Observable<Seat[]> { return this.http.get<Seat[]>(`${API_URL}/events/${eventId}/seats`); }

  reserve(eventId: number, seatIds: number[]): Observable<Reservation> {
    return this.http.post<Reservation>(`${API_URL}/events/${eventId}/reservations`, { seatIds });
  }

  pay(orderId: number): Observable<{ orderId: number; status: string }> {
    return this.http.post<{ orderId: number; status: string }>(`${API_URL}/orders/${orderId}/payment`, {});
  }

  order(orderId: number): Observable<Order> { return this.http.get<Order>(`${API_URL}/orders/${orderId}`); }

  stats(eventId: number): Observable<EventStats> { return this.http.get<EventStats>(`${API_URL}/admin/events/${eventId}/stats`); }

  integrationLog(limit = 50): Observable<IntegrationLogEntry[]> {
    return this.http.get<IntegrationLogEntry[]>(`${API_URL}/admin/integration-log`, { params: { limit } });
  }

  exportAttendance(eventId: number): Observable<{ eventId: number; exportedLines: number }> {
    return this.http.post<{ eventId: number; exportedLines: number }>(`${API_URL}/admin/events/${eventId}/attendance-export`, {});
  }
}

/** Pulls the server's error text out of an RFC 7807 problem response. */
export function problemDetail(error: unknown, fallback: string): string {
  const detail = (error as { error?: { detail?: string } })?.error?.detail;
  return detail ?? fallback;
}
