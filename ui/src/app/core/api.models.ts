export type SeatStatus = 'FREE' | 'HELD' | 'SOLD';
export type OrderStatus = 'PENDING_PAYMENT' | 'PAID' | 'FAILED' | 'EXPIRED';
export type Role = 'CUSTOMER' | 'ADMIN';

export interface LoginResponse { accessToken: string; expiresAt: string; role: Role; }
export interface EventSummary { id: number; name: string; startsAt: string; saleOpensAt: string; status: string; }
export interface Seat { id: number; section: string; row: string; number: number; priceTier: string; status: SeatStatus; }
export interface Reservation { orderId: number; expiresAt: string; totalAmount: number; currency: string; }
export interface Order {
  id: number; eventId: number; customerRef: string; status: OrderStatus;
  totalAmount: number; currency: string; seatIds: number[]; createdAt: string;
}
export interface EventStats { eventId: number; free: number; held: number; sold: number; total: number; }
export interface IntegrationLogEntry {
  id: number; createdAt: string; channel: string; direction: string;
  payloadRef: string | null; status: string; error: string | null; attempts: number;
}
export interface PaymentAccepted { orderId: number; status: string; chargedAmount: number; currency: string; }
