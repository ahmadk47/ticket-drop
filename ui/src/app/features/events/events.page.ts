import { DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TicketApiService } from '../../core/ticket-api.service';

@Component({
  selector: 'td-events-page',
  imports: [RouterLink, DatePipe],
  template: `
    <span class="eyebrow">Live drops</span>
    <h1>Upcoming shows</h1>
    <p class="lead">Pick a show, grab up to 6 seats and pay before your 5-minute hold runs out.</p>
    <div class="grid">
      @for (event of events(); track event.id) {
        <a class="card event" [routerLink]="['/events', event.id]">
          <div class="poster">
            <span class="month">{{ event.startsAt | date: 'MMM' }}</span>
            <span class="day">{{ event.startsAt | date: 'd' }}</span>
          </div>
          <div class="info">
            <span class="pill" [class]="'pill ' + event.status">{{ label(event.status) }}</span>
            <h3>{{ event.name }}</h3>
            <span class="hint">{{ event.startsAt | date: 'EEEE · h:mm a' }}</span>
          </div>
          <span class="go">Choose seats →</span>
        </a>
      } @empty {
        <div class="card empty">No shows on sale yet.</div>
      }
    </div>
  `,
  styles: `
    .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(17rem, 1fr)); gap: 1rem; }
    .event { display: flex; flex-direction: column; gap: 1rem; text-decoration: none; color: inherit; padding: 0; overflow: hidden;
             transition: transform .15s, box-shadow .15s, border-color .15s; }
    .event:hover { transform: translateY(-3px); border-color: var(--accent); }
    .poster { display: flex; flex-direction: column; justify-content: flex-end; height: 8.5rem; padding: 1rem 1.25rem; color: #fff;
              background: radial-gradient(circle at 20% 20%, rgb(255 255 255 / .25), transparent 40%),
                          linear-gradient(135deg, var(--accent), var(--accent-2)); }
    .month { text-transform: uppercase; letter-spacing: .15em; font-size: .75rem; font-weight: 600; opacity: .85; }
    .day { font-family: var(--display); font-size: 2.6rem; font-weight: 700; line-height: 1; }
    .info { display: flex; flex-direction: column; align-items: flex-start; gap: .35rem; padding: 0 1.25rem; }
    .info h3 { margin: .2rem 0 0; font-size: 1.15rem; }
    .go { padding: 0 1.25rem 1.25rem; color: var(--accent); font-weight: 600; font-size: .9rem; }
  `,
})
export class EventsPage {
  readonly events = toSignal(inject(TicketApiService).events(), { initialValue: [] });

  label(status: string): string {
    return status.replace('_', ' ').toLowerCase().replace(/^./, c => c.toUpperCase());
  }
}
