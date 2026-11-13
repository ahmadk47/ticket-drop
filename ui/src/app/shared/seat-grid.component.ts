import { Component, computed, input, output } from '@angular/core';
import { Seat } from '../core/api.models';

interface Row { label: string; seats: Seat[]; }
interface Section { name: string; tier: string; rows: Row[]; }

@Component({
  selector: 'td-seat-grid',
  template: `
    <div class="stage">Stage</div>
    @for (section of sections(); track section.name) {
      <section>
        <header><h3>{{ section.name }}</h3><span class="pill">{{ section.tier }}</span></header>
        <div class="rows">
          @for (row of section.rows; track row.label) {
            <div class="row">
              <span class="row-label">{{ row.label }}</span>
              @for (seat of row.seats; track seat.id) {
                <button type="button" [class]="seatClass(seat)" [disabled]="seat.status !== 'FREE'"
                        [title]="'Row ' + row.label + ', seat ' + seat.number + ' · ' + seat.status.toLowerCase()"
                        (click)="toggle.emit(seat)">{{ seat.number }}</button>
              }
              <span class="row-label">{{ row.label }}</span>
            </div>
          }
        </div>
      </section>
    }
  `,
  styles: `
    :host { display: block; overflow-x: auto; }
    .stage { margin: 0 auto 2rem; max-width: 28rem; padding: .6rem; text-align: center; border-radius: 0 0 50% 50% / 0 0 100% 100%;
             text-transform: uppercase; letter-spacing: .3em; font-size: .75rem; font-weight: 600; color: #fff;
             background: linear-gradient(135deg, var(--accent), var(--accent-2)); box-shadow: 0 12px 40px -12px var(--accent); }
    section { margin-bottom: 1.75rem; }
    header { display: flex; align-items: center; justify-content: center; gap: .6rem; margin-bottom: .75rem; }
    h3 { margin: 0; font-size: 1rem; }
    .rows { display: flex; flex-direction: column; align-items: center; gap: 5px; min-width: max-content; }
    .row { display: flex; gap: 5px; align-items: center; }
    .row-label { width: 1.4rem; text-align: center; color: var(--muted); font-size: .72rem; font-weight: 600; }
    button { width: 1.85rem; height: 1.85rem; padding: 0; font-size: .68rem; font-weight: 600; border-radius: 8px 8px 5px 5px;
             color: var(--accent); background: var(--free); border: 1px solid var(--free-border); transition: transform .1s, background .15s; }
    button.free:hover { transform: scale(1.15); background: var(--accent-soft); filter: none; }
    button.held { background: var(--held); border-color: transparent; color: transparent; opacity: 1; }
    button.sold { background: var(--sold); border-color: transparent; color: transparent; opacity: 1; }
    button.selected { color: #fff; border-color: transparent; background: linear-gradient(135deg, var(--accent), var(--accent-2));
                      transform: scale(1.1); box-shadow: 0 4px 12px -4px var(--accent); }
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
    return this.selected().has(seat.id) ? 'selected' : seat.status.toLowerCase();
  }
}
