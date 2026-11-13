import { Routes } from '@angular/router';
import { AdminPage } from './features/admin/admin.page';
import { CheckoutPage } from './features/checkout/checkout.page';
import { EventsPage } from './features/events/events.page';
import { SeatMapPage } from './features/events/seat-map.page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'events' },
  { path: 'events', component: EventsPage },
  { path: 'events/:id', component: SeatMapPage },
  { path: 'checkout/:orderId', component: CheckoutPage },
  { path: 'admin', component: AdminPage },
  { path: '**', redirectTo: 'events' },
];
