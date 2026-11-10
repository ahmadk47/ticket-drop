import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Component, DestroyRef, OnInit, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { interval, startWith, switchMap, takeWhile } from 'rxjs';
import { Order, PaymentAccepted } from '../../core/api.models';
import { TicketApiService, problemDetail } from '../../core/ticket-api.service';

const HOLD_MINUTES = 5;
const POLL_MS = 2000;

@Component({
  selector: 'td-checkout-page',
  imports: [CurrencyPipe, FormsModule],
  template: `
    <h1>Checkout</h1>
    @if (order(); as o) {
      <div class="card narrow">
        <p>Order <strong>#{{ o.id }}</strong> · {{ o.seatIds.length }} seat(s)</p>
        <p class="total">{{ o.totalAmount | currency: o.currency }}</p>
        <p>Status: <span class="badge" [class]="o.status">{{ o.status }}</span></p>
        @switch (o.status) {
          @case ('PENDING_PAYMENT') {
            <p>Seats held for <strong>{{ remaining() }}</strong></p>
            @if (charged(); as c) {
              <p>Charged {{ c.chargedAmount | currency: c.currency }} (incl. service fee). Waiting for the payment provider…</p>
            } @else {
              <label>Promo code <input name="promo" [(ngModel)]="promoCode" placeholder="optional" /></label>
              <button type="button" (click)="pay()" [disabled]="paying() || remainingMs() <= 0">Pay now</button>
            }
          }
          @case ('PAID') { <p class="ok">Paid. Your e-tickets have been issued.</p> }
          @case ('FAILED') { <p class="error">Payment failed; the seats were released.</p> }
          @case ('EXPIRED') { <p class="error">The hold expired; the seats were released.</p> }
        }
        @if (error()) { <p class="error">{{ error() }}</p> }
      </div>
    } @else {
      <p>Loading order…</p>
    }
  `,
  styles: `.total { font-size: 1.6rem; margin: .25rem 0; } .ok { color: var(--ok); }`,
})
export class CheckoutPage implements OnInit {
  readonly orderId = input.required<string>();

  private readonly api = inject(TicketApiService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly expiresAt = signal<number | null>(
    (inject(Router).getCurrentNavigation()?.extras.state?.['expiresAt'] as string | undefined)
      ? Date.parse(inject(Router).getCurrentNavigation()!.extras.state!['expiresAt']) : null,
  );
  private readonly now = signal(Date.now());

  readonly order = signal<Order | null>(null);
  promoCode = '';
  readonly paying = signal(false);
  readonly charged = signal<PaymentAccepted | null>(null);
  readonly error = signal<string | null>(null);
  readonly remainingMs = computed(() => Math.max(0, (this.expiresAt() ?? 0) - this.now()));
  readonly remaining = computed(() => {
    const total = Math.ceil(this.remainingMs() / 1000);
    return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, '0')}`;
  });

  ngOnInit(): void {
    interval(1000).pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.now.set(Date.now()));
    interval(POLL_MS).pipe(
      startWith(0),
      switchMap(() => this.api.order(Number(this.orderId()))),
      takeWhile(order => order.status === 'PENDING_PAYMENT', true),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe({
      next: order => {
        this.order.set(order);
        if (this.expiresAt() === null) this.expiresAt.set(Date.parse(order.createdAt) + HOLD_MINUTES * 60_000);
      },
      error: err => this.error.set(problemDetail(err, 'Could not load the order')),
    });
  }

  pay(): void {
    this.paying.set(true);
    this.error.set(null);
    this.api.pay(Number(this.orderId()), this.promoCode.trim()).subscribe({
      next: res => this.charged.set(res),
      error: err => {
        this.error.set(problemDetail(err, 'Payment could not be started'));
        this.paying.set(false);
      },
    });
  }
}
