import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { Injector, inject } from '@angular/core';
import { Observable, catchError, finalize, from, shareReplay, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** One login dialog at a time, even when several requests get a 401 together. */
let pendingLogin: Observable<boolean> | null = null;

/**
 * Adds the gateway credentials to every API call. When the gateway answers 401
 * (write request without a valid login), asks for a login and replays the request once.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const injector = inject(Injector);

  const withAuth = (r: HttpRequest<unknown>) => {
    const header = auth.authorization();
    return header ? r.clone({ setHeaders: { Authorization: header } }) : r;
  };

  return next(withAuth(req)).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse) || error.status !== 401) {
        return throwError(() => error);
      }
      const rejected = auth.authorization() !== null;
      if (rejected) auth.logout();
      pendingLogin ??= from(import('./login-prompt')).pipe(
        switchMap(({ openLogin }) => openLogin(injector, rejected)),
        finalize(() => (pendingLogin = null)),
        shareReplay(1),
      );
      return pendingLogin.pipe(switchMap((ok) => (ok ? next(withAuth(req)) : throwError(() => error))));
    }),
  );
};
