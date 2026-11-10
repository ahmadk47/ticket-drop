import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { problemDetail } from '../../core/ticket-api.service';

@Component({
  selector: 'td-login-page',
  imports: [FormsModule],
  template: `
    <h1>Sign in</h1>
    <form class="card narrow" (ngSubmit)="submit()">
      <label>Username <input name="username" [(ngModel)]="username" autocomplete="username" required /></label>
      <label>Password <input name="password" type="password" [(ngModel)]="password" autocomplete="current-password" required /></label>
      @if (error()) { <p class="error">{{ error() }}</p> }
      <button type="submit" [disabled]="busy()">Sign in</button>
      <p class="hint">Dev users: customer1 / customer-pass, admin / admin-pass</p>
    </form>
  `,
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  username = '';
  password = '';
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);

  submit(): void {
    this.busy.set(true);
    this.error.set(null);
    this.auth.login(this.username, this.password).subscribe({
      next: res => {
        const fallback = res.role === 'ADMIN' ? '/admin' : '/events';
        this.router.navigateByUrl(this.route.snapshot.queryParamMap.get('returnUrl') ?? fallback);
      },
      error: err => {
        this.error.set(problemDetail(err, 'Login failed'));
        this.busy.set(false);
      },
    });
  }
}
