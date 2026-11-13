import { Component, DestroyRef, OnInit, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { interval, startWith, switchMap } from 'rxjs';
import { Seat } from '../../core/api.models';
import { TicketApiService, problemDetail } from '../../core/ticket-api.service';
import { SeatGridComponent } from '../../shared/seat-grid.component';

const MAX_SEATS = 6;
const REFRESH_MS = 2000;

@Component({
  selector: 'td-seat-map-page',
  imports: [SeatGridComponent],
  template: `
    <span class="eyebrow">Seat map · live</span>
    <h1>Pick your seats</h1>
    <div class="legend">
      <span><i class="free"></i>Free</span><span><i class="held"></i>Held</span>
      <span><i class="sold"></i>Sold</span><span><i class="mine"></i>Yours</span>
      <span class="count">{{ freeCount() }} free · updates every 2 s</span>
    </div>
    <div class="card map"><td-seat-grid [seats]="seats()" [selected]="selected()" (toggle)="toggle($event)" /></div>
    <div class="bar card">
      <div class="summary">
        <strong>{{ selected().size }} / ${MAX_SEATS}</strong>
        <span class="hint">seats selected</span>
      </div>
      @if (error()) { <span class="error">{{ error() }}</span> }
      <input placeholder="Your name" [value]="customerRef()" (input)="customerRef.set($any($event.target).value)" />
      <button type="button" [disabled]="selected().size === 0 || !customerRef().trim() || busy()" (click)="reserve()">
        {{ busy() ? 'Holding…' : 'Hold seats' }}
      </button>
    </div>
  `,
  styles: `
    .legend { display: flex; flex-wrap: wrap; gap: 1rem; align-items: center; margin: 1rem 0; color: var(--muted); font-size: .85rem; }
    .legend span { display: inline-flex; align-items: center; gap: .4rem; }
    .legend i { width: .9rem; height: .9rem; border-radius: 4px; display: inline-block; }
    .legend .free { background: var(--free); border: 1px solid var(--free-border); }
    .legend .held { background: var(--held); } .legend .sold { background: var(--sold); }
    .legend .mine { background: linear-gradient(135deg, var(--accent), var(--accent-2)); }
    .legend .count { margin-left: auto; }
    .map { padding: 1.5rem 1rem; margin-bottom: 5.5rem; }
    .bar { position: fixed; left: 50%; bottom: 1rem; transform: translateX(-50%); width: min(60rem, calc(100% - 32px));
           display: flex; flex-wrap: wrap; gap: .75rem; align-items: center; padding: .75rem 1rem; z-index: 5; }
    .summary { display: flex; flex-direction: column; line-height: 1.2; margin-right: auto; }
    .summary strong { font-family: var(--display); font-size: 1.3rem; }
    input { width: 12rem; }
  `,
})
export class SeatMapPage implements OnInit {
  readonly id = input.required<string>();

  private readonly api = inject(TicketApiService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly seats = signal<Seat[]>([]);
  readonly selected = signal<ReadonlySet<number>>(new Set());
  readonly customerRef = signal('');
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
    this.busy.set(true);
    this.error.set(null);
    this.api.reserve(Number(this.id()), this.customerRef().trim(), [...this.selected()]).subscribe({
      next: res => this.router.navigate(['/checkout', res.orderId], { state: { expiresAt: res.expiresAt } }),
      error: err => {
        this.error.set(problemDetail(err, 'Reservation failed'));
        this.busy.set(false);
      },
    });
  }
}
