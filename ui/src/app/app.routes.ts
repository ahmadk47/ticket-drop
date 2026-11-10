import { Routes } from '@angular/router';
import { adminGuard, customerGuard } from './core/auth.guards';
import { AdminPage } from './features/admin/admin.page';
import { CheckoutPage } from './features/checkout/checkout.page';
import { EventsPage } from './features/events/events.page';
import { SeatMapPage } from './features/events/seat-map.page';
import { LoginPage } from './features/login/login.page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'events' },
  { path: 'login', component: LoginPage },
  { path: 'events', component: EventsPage },
  { path: 'events/:id', component: SeatMapPage },
  { path: 'checkout/:orderId', component: CheckoutPage, canActivate: [customerGuard] },
  { path: 'admin', component: AdminPage, canActivate: [adminGuard] },
  { path: '**', redirectTo: 'events' },
];
