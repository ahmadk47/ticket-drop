import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, interval, startWith, switchMap } from 'rxjs';
import { EventStats, IntegrationLogEntry } from '../../core/api.models';
import { TicketApiService } from '../../core/ticket-api.service';

const EVENT_ID = 1;

@Component({
  selector: 'td-admin-page',
  imports: [DatePipe, DecimalPipe],
  template: `
    <span class="eyebrow">Back office · event #${EVENT_ID}</span>
    <h1>Sales dashboard</h1>
    <p class="lead">Live seat counts and every message exchanged with the outside world. Refreshes every 3 s.</p>
    @if (stats(); as s) {
      <div class="tiles">
        <div class="card tile"><span class="hint">Sold</span><strong>{{ s.sold }}</strong></div>
        <div class="card tile"><span class="hint">Held</span><strong>{{ s.held }}</strong></div>
        <div class="card tile"><span class="hint">Free</span><strong>{{ s.free }}</strong></div>
        <div class="card tile"><span class="hint">Capacity</span><strong>{{ s.total }}</strong></div>
      </div>
      <div class="card progress">
        <div class="bar">
          <span class="sold" [style.width.%]="pct(s.sold, s.total)"></span>
          <span class="held" [style.width.%]="pct(s.held, s.total)"></span>
        </div>
        <span class="hint">{{ pct(s.sold, s.total) | number: '1.0-0' }}% sold · {{ pct(s.held, s.total) | number: '1.0-0' }}% on hold</span>
      </div>
    }
    <h2>Integration log</h2>
    <div class="card table">
      <table>
        <thead><tr><th>Time</th><th>Channel</th><th>Dir</th><th>Ref</th><th>Status</th><th>Tries</th><th>Error</th></tr></thead>
        <tbody>
          @for (e of log(); track e.id) {
            <tr>
              <td class="mono">{{ e.createdAt | date: 'HH:mm:ss' }}</td><td class="mono">{{ e.channel }}</td>
              <td><span class="pill">{{ e.direction }}</span></td><td class="mono">{{ e.payloadRef }}</td>
              <td><span class="pill" [class]="'pill ' + e.status">{{ e.status }}</span></td>
              <td>{{ e.attempts }}</td><td class="err">{{ e.error }}</td>
            </tr>
          } @empty {
            <tr><td colspan="7" class="empty">No messages yet.</td></tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: `
    .tiles { display: grid; grid-template-columns: repeat(auto-fit, minmax(9rem, 1fr)); gap: 1rem; }
    .tile { display: flex; flex-direction: column; gap: .2rem; }
    .tile strong { font-family: var(--display); font-size: 2.2rem; line-height: 1.1; }
    .progress { margin-top: 1rem; display: flex; flex-direction: column; gap: .5rem; }
    .bar { display: flex; height: 10px; border-radius: 99px; overflow: hidden; background: var(--surface-2); }
    .bar .sold { background: linear-gradient(90deg, var(--accent), var(--accent-2)); transition: width .6s; }
    .bar .held { background: var(--held); transition: width .6s; }
    .table { padding: 0; overflow-x: auto; }
    table { width: 100%; border-collapse: collapse; font-size: .85rem; }
    th { text-align: left; font-weight: 600; color: var(--muted); font-size: .75rem; text-transform: uppercase; letter-spacing: .06em;
         padding: .75rem 1rem; background: var(--surface-2); border-bottom: 1px solid var(--border); }
    td { padding: .6rem 1rem; border-bottom: 1px solid var(--border); white-space: nowrap; }
    tr:last-child td { border-bottom: 0; }
    tbody tr:hover { background: var(--surface-2); }
    .mono { font-family: ui-monospace, monospace; font-size: .8rem; }
    .err { color: var(--error); white-space: normal; max-width: 18rem; }
  `,
})
export class AdminPage implements OnInit {
  private readonly api = inject(TicketApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly stats = signal<EventStats | null>(null);
  readonly log = signal<IntegrationLogEntry[]>([]);

  ngOnInit(): void {
    interval(3000).pipe(
      startWith(0),
      switchMap(() => forkJoin({ stats: this.api.stats(EVENT_ID), log: this.api.integrationLog(50) })),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(({ stats, log }) => {
      this.stats.set(stats);
      this.log.set(log);
    });
  }

  pct(part: number, total: number): number {
    return total ? (part / total) * 100 : 0;
  }
}
