import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, interval, startWith, switchMap } from 'rxjs';
import { EventStats, IntegrationLogEntry } from '../../core/api.models';
import { TicketApiService, problemDetail } from '../../core/ticket-api.service';

const EVENT_ID = 1;

@Component({
  selector: 'td-admin-page',
  imports: [DatePipe],
  template: `
    <h1>Admin</h1>
    @if (stats(); as s) {
      <div class="tiles">
        <div class="card tile"><span>Sold</span><strong>{{ s.sold }}</strong></div>
        <div class="card tile"><span>Held</span><strong>{{ s.held }}</strong></div>
        <div class="card tile"><span>Free</span><strong>{{ s.free }}</strong></div>
        <div class="card tile"><span>Total</span><strong>{{ s.total }}</strong></div>
      </div>
    }
    <p>
      <button type="button" (click)="exportAttendance()">Send attendance list to venue (SFTP)</button>
      @if (message()) { <span class="hint">{{ message() }}</span> }
    </p>
    <h2>Integration log</h2>
    <table>
      <thead><tr><th>Time</th><th>Channel</th><th>Dir</th><th>Ref</th><th>Status</th><th>Attempts</th><th>Error</th></tr></thead>
      <tbody>
        @for (e of log(); track e.id) {
          <tr [class]="e.status">
            <td>{{ e.createdAt | date: 'HH:mm:ss' }}</td><td>{{ e.channel }}</td><td>{{ e.direction }}</td>
            <td>{{ e.payloadRef }}</td><td>{{ e.status }}</td><td>{{ e.attempts }}</td><td>{{ e.error }}</td>
          </tr>
        }
      </tbody>
    </table>
  `,
  styles: `
    .tiles { display: grid; grid-template-columns: repeat(auto-fit, minmax(8rem, 1fr)); gap: .75rem; margin-bottom: 1rem; }
    .tile { display: flex; flex-direction: column; } .tile strong { font-size: 1.8rem; }
    table { width: 100%; border-collapse: collapse; font-size: .85rem; }
    th, td { text-align: left; padding: .35rem .5rem; border-bottom: 1px solid var(--border); }
    tr.DEAD_LETTERED, tr.FAILED { color: var(--error); }
  `,
})
export class AdminPage implements OnInit {
  private readonly api = inject(TicketApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly stats = signal<EventStats | null>(null);
  readonly log = signal<IntegrationLogEntry[]>([]);
  readonly message = signal<string | null>(null);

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

  exportAttendance(): void {
    this.api.exportAttendance(EVENT_ID).subscribe({
      next: res => this.message.set(`Sent ${res.exportedLines} sold seats.`),
      error: err => this.message.set(problemDetail(err, 'Export failed')),
    });
  }
}
