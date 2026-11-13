import { CurrencyPipe } from '@angular/common';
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
  imports: [CurrencyPipe],
  template: `
    <span class="eyebrow">Checkout</span>
    <h1>Almost yours</h1>
    @if (order(); as o) {
      <div class="ticket card">
        <div class="main">
          <div class="head">
            <span class="hint">Order #{{ o.id }} · {{ o.customerRef }}</span>
            <span class="pill" [class]="'pill ' + o.status">{{ statusLabel(o.status) }}</span>
          </div>
          <div class="total">{{ o.totalAmount | currency: o.currency }}</div>
          <span class="hint">{{ o.seatIds.length }} seat(s) · service fee added at payment</span>

          @switch (o.status) {
            @case ('PENDING_PAYMENT') {
              <div class="timer">
                <div class="track"><div class="fill" [style.width.%]="holdPercent()"></div></div>
                <span>Seats held for <strong>{{ remaining() }}</strong></span>
              </div>
              @if (charged(); as c) {
                <div class="notice">
                  <span class="spinner"></span>
                  Charging {{ c.chargedAmount | currency: c.currency }}… waiting for the payment provider.
                </div>
              } @else {
                <button type="button" class="pay" (click)="pay()" [disabled]="paying() || remainingMs() <= 0">Pay now</button>
              }
            }
            @case ('PAID') { <div class="notice ok">🎉 You're going! Your e-tickets have been issued.</div> }
            @case ('FAILED') { <div class="notice bad">Payment failed, so the seats were released.</div> }
            @case ('EXPIRED') { <div class="notice bad">The hold ran out, so the seats were released.</div> }
          }
          @if (error()) { <p class="error">{{ error() }}</p> }
        </div>
        <div class="stub">
          <span class="stub-label">Admit</span>
          <strong>{{ o.seatIds.length }}</strong>
        </div>
      </div>
    } @else {
      <div class="card empty">Loading your order…</div>
    }
  `,
  styles: `
    .ticket { display: flex; padding: 0; max-width: 40rem; margin-top: 1.5rem; overflow: hidden; }
    .main { flex: 1; display: flex; flex-direction: column; gap: .5rem; padding: 1.5rem; }
    .head { display: flex; justify-content: space-between; align-items: center; gap: 1rem; }
    .total { font-family: var(--display); font-size: 2.6rem; font-weight: 700; letter-spacing: -.03em; }
    .stub { position: relative; display: flex; flex-direction: column; align-items: center; justify-content: center; width: 7rem;
            color: #fff; background: linear-gradient(160deg, var(--accent), var(--accent-2)); border-left: 2px dashed rgb(255 255 255 / .5); }
    .stub::before, .stub::after { content: ''; position: absolute; left: -.8rem; width: 1.5rem; height: 1.5rem; border-radius: 50%; background: var(--bg); }
    .stub::before { top: -.75rem; } .stub::after { bottom: -.75rem; }
    .stub-label { text-transform: uppercase; letter-spacing: .2em; font-size: .7rem; opacity: .85; }
    .stub strong { font-family: var(--display); font-size: 2.4rem; line-height: 1; }
    .timer { display: flex; flex-direction: column; gap: .4rem; margin: .75rem 0; font-size: .9rem; }
    .track { height: 6px; border-radius: 99px; background: var(--surface-2); overflow: hidden; }
    .fill { height: 100%; border-radius: 99px; background: linear-gradient(90deg, var(--accent), var(--accent-2)); transition: width 1s linear; }
    .pay { align-self: flex-start; padding: .75rem 2rem; }
    .notice { display: flex; align-items: center; gap: .6rem; padding: .8rem 1rem; border-radius: 10px; background: var(--accent-soft); margin-top: .5rem; }
    .notice.ok { background: var(--ok-soft); color: var(--ok); font-weight: 600; }
    .notice.bad { background: var(--error-soft); color: var(--error); }
    .spinner { width: 1rem; height: 1rem; border-radius: 50%; border: 2px solid var(--accent); border-right-color: transparent; animation: spin .8s linear infinite; }
    @keyframes spin { to { transform: rotate(360deg); } }
    @media (max-width: 30rem) { .stub { width: 4.5rem; } .total { font-size: 2rem; } }
  `,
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
  readonly paying = signal(false);
  readonly charged = signal<PaymentAccepted | null>(null);
  readonly error = signal<string | null>(null);
  readonly remainingMs = computed(() => Math.max(0, (this.expiresAt() ?? 0) - this.now()));
  readonly holdPercent = computed(() => (this.remainingMs() / (HOLD_MINUTES * 60_000)) * 100);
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

  statusLabel(status: string): string {
    return { PENDING_PAYMENT: 'Awaiting payment', PAID: 'Paid', FAILED: 'Failed', EXPIRED: 'Expired' }[status] ?? status;
  }

  pay(): void {
    this.paying.set(true);
    this.error.set(null);
    this.api.pay(Number(this.orderId())).subscribe({
      next: res => this.charged.set(res),
      error: err => {
        this.error.set(problemDetail(err, 'Payment could not be started'));
        this.paying.set(false);
      },
    });
  }
}
