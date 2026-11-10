import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { LoginResponse, Role } from './api.models';
import { API_URL } from './config';

interface Session { token: string; username: string; role: Role; expiresAt: string; }

const STORAGE_KEY = 'ticketdrop.session';

/** Holds the JWT in memory and sessionStorage (cleared when the tab closes). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly session = signal<Session | null>(AuthService.restore());

  readonly isLoggedIn = computed(() => this.session() !== null);
  readonly username = computed(() => this.session()?.username ?? null);
  readonly role = computed(() => this.session()?.role ?? null);

  token(): string | null {
    const current = this.session();
    if (current && new Date(current.expiresAt) <= new Date()) {
      this.logout();
      return null;
    }
    return current?.token ?? null;
  }

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${API_URL}/auth/login`, { username, password }).pipe(
      tap(res => this.store({ token: res.accessToken, username, role: res.role, expiresAt: res.expiresAt })),
    );
  }

  logout(): void {
    this.session.set(null);
    try { sessionStorage.removeItem(STORAGE_KEY); } catch { /* storage unavailable */ }
  }

  private store(session: Session): void {
    this.session.set(session);
    try { sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session)); } catch { /* storage unavailable */ }
  }

  private static restore(): Session | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as Session) : null;
    } catch {
      return null;
    }
  }
}
