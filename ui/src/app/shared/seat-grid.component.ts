import { Component, computed, input, output } from '@angular/core';
import { Seat } from '../core/api.models';

interface Row { label: string; seats: Seat[]; }
interface Section { name: string; tier: string; rows: Row[]; }

/** SVG-free seat grid: one button per seat, grouped by section and row. */
@Component({
  selector: 'td-seat-grid',
  template: `
    @for (section of sections(); track section.name) {
      <section class="section">
        <h3>{{ section.name }} <small>{{ section.tier }}</small></h3>
        @for (row of section.rows; track row.label) {
          <div class="row">
            <span class="row-label">{{ row.label }}</span>
            @for (seat of row.seats; track seat.id) {
              <button type="button" class="seat" [class]="seatClass(seat)"
                      [disabled]="seat.status !== 'FREE'" [title]="row.label + seat.number + ' · ' + seat.status"
                      (click)="toggle.emit(seat)">{{ seat.number }}</button>
            }
          </div>
        }
      </section>
    }
  `,
  styles: `
    .section { margin-bottom: 1.25rem; }
    h3 { margin: 0 0 .5rem; font-size: 1rem; }
    h3 small { color: var(--muted); font-weight: normal; margin-left: .5rem; }
    .row { display: flex; gap: 3px; align-items: center; margin-bottom: 3px; flex-wrap: wrap; }
    .row-label { width: 1.5rem; color: var(--muted); font-size: .8rem; }
    .seat { width: 1.9rem; height: 1.6rem; font-size: .7rem; border: 1px solid var(--border); border-radius: 4px; cursor: pointer; }
    .seat.free { background: var(--free); }
    .seat.held { background: var(--held); cursor: not-allowed; }
    .seat.sold { background: var(--sold); color: #fff; cursor: not-allowed; }
    .seat.selected { background: var(--accent); color: #fff; }
  `,
})
export class SeatGridComponent {
  readonly seats = input.required<Seat[]>();
  readonly selected = input<ReadonlySet<number>>(new Set());
  readonly toggle = output<Seat>();

  readonly sections = computed<Section[]>(() => {
    const bySection = new Map<string, Section>();
    for (const seat of this.seats()) {
      let section = bySection.get(seat.section);
      if (!section) bySection.set(seat.section, section = { name: seat.section, tier: seat.priceTier, rows: [] });
      let row = section.rows.find(r => r.label === seat.row);
      if (!row) section.rows.push(row = { label: seat.row, seats: [] });
      row.seats.push(seat);
    }
    return [...bySection.values()];
  });

  seatClass(seat: Seat): string {
    if (this.selected().has(seat.id)) return 'seat selected';
    return 'seat ' + seat.status.toLowerCase();
  }
}
