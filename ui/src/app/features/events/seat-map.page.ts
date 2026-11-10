import { Component, DestroyRef, OnInit, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { interval, startWith, switchMap } from 'rxjs';
import { Seat } from '../../core/api.models';
import { AuthService } from '../../core/auth.service';
import { TicketApiService, problemDetail } from '../../core/ticket-api.service';
import { SeatGridComponent } from '../../shared/seat-grid.component';

const MAX_SEATS = 6;
const REFRESH_MS = 2000;

@Component({
  selector: 'td-seat-map-page',
  imports: [SeatGridComponent],
  template: `
    <h1>Pick your seats</h1>
    <div class="legend">
      <span class="dot free"></span> free <span class="dot held"></span> held
      <span class="dot sold"></span> sold <span class="dot selected"></span> yours
      <span class="spacer"></span>
      {{ freeCount() }} free · refreshes every 2 s
    </div>
    <td-seat-grid [seats]="seats()" [selected]="selected()" (toggle)="toggle($event)" />
    <div class="bar">
      <span>{{ selected().size }} / ${MAX_SEATS} selected</span>
      @if (error()) { <span class="error">{{ error() }}</span> }
      <button type="button" [disabled]="selected().size === 0 || busy()" (click)="reserve()">Reserve</button>
    </div>
  `,
  styles: `
    .legend { display: flex; gap: .4rem; align-items: center; margin-bottom: 1rem; color: var(--muted); font-size: .85rem; }
    .dot { width: .8rem; height: .8rem; border-radius: 3px; display: inline-block; border: 1px solid var(--border); }
    .dot.free { background: var(--free); } .dot.held { background: var(--held); }
    .dot.sold { background: var(--sold); } .dot.selected { background: var(--accent); }
    .spacer { flex: 1; }
    .bar { position: sticky; bottom: 0; display: flex; gap: 1rem; align-items: center; justify-content: flex-end;
           padding: .75rem; background: var(--surface); border-top: 1px solid var(--border); }
  `,
})
export class SeatMapPage implements OnInit {
  /** Route parameter (component input binding). */
  readonly id = input.required<string>();

  private readonly api = inject(TicketApiService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly seats = signal<Seat[]>([]);
  readonly selected = signal<ReadonlySet<number>>(new Set());
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly freeCount = computed(() => this.seats().filter(s => s.status === 'FREE').length);

  ngOnInit(): void {
    interval(REFRESH_MS).pipe(
      startWith(0),
      switchMap(() => this.api.seats(Number(this.id()))),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(seats => {
      this.seats.set(seats);
      // Drop selections someone else grabbed in the meantime.
      const free = new Set(seats.filter(s => s.status === 'FREE').map(s => s.id));
      this.selected.update(sel => new Set([...sel].filter(id => free.has(id))));
    });
  }

  toggle(seat: Seat): void {
    this.selected.update(sel => {
      const next = new Set(sel);
      if (next.has(seat.id)) next.delete(seat.id);
      else if (next.size < MAX_SEATS) next.add(seat.id);
      return next;
    });
  }

  reserve(): void {
    if (!this.auth.isLoggedIn() || this.auth.role() !== 'CUSTOMER') {
      this.router.navigate(['/login'], { queryParams: { returnUrl: this.router.url } });
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.api.reserve(Number(this.id()), [...this.selected()]).subscribe({
      next: res => this.router.navigate(['/checkout', res.orderId], { state: { expiresAt: res.expiresAt } }),
      error: err => {
        this.error.set(problemDetail(err, 'Reservation failed'));
        this.busy.set(false);
      },
    });
  }
}
