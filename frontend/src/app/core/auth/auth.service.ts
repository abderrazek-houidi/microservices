import { Injectable, signal } from '@angular/core';

const KEY = 'achat-auth';

/**
 * Credentials for the API Gateway. Reads are public; write requests (POST / PUT / DELETE)
 * need a login. Kept for the browser session only (sessionStorage).
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly header = signal<string | null>(read());

  /** Value of the Authorization header, or null when not logged in. */
  readonly authorization = this.header.asReadonly();

  username(): string | null {
    const h = this.header();
    return h ? atob(h.slice('Basic '.length)).split(':')[0] : null;
  }

  login(username: string, password: string): void {
    const value = 'Basic ' + btoa(`${username}:${password}`);
    this.header.set(value);
    write(value);
  }

  logout(): void {
    this.header.set(null);
    write(null);
  }
}

function read(): string | null {
  try {
    return sessionStorage.getItem(KEY);
  } catch {
    return null;
  }
}

function write(value: string | null): void {
  try {
    if (value) sessionStorage.setItem(KEY, value);
    else sessionStorage.removeItem(KEY);
  } catch {
    /* storage unavailable (private mode): keep the login in memory only */
  }
}
