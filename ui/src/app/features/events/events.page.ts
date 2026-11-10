import { DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TicketApiService } from '../../core/ticket-api.service';

@Component({
  selector: 'td-events-page',
  imports: [RouterLink, DatePipe],
  template: `
    <h1>Events</h1>
    @for (event of events(); track event.id) {
      <a class="card event" [routerLink]="['/events', event.id]">
        <strong>{{ event.name }}</strong>
        <span>{{ event.startsAt | date: 'medium' }}</span>
        <span class="badge">{{ event.status }}</span>
      </a>
    } @empty {
      <p>No events yet.</p>
    }
  `,
  styles: `.event { display: flex; gap: 1rem; align-items: center; text-decoration: none; color: inherit; }`,
})
export class EventsPage {
  readonly events = toSignal(inject(TicketApiService).events(), { initialValue: [] });
}
