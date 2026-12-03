import { Injector } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Observable, map } from 'rxjs';
import { LoginDialog, LoginDialogData } from './login-dialog';

/**
 * Opens the login dialog. Loaded on demand (dynamic import), so the dialog code is not
 * part of the initial bundle. Emits true when credentials were entered.
 */
export function openLogin(injector: Injector, rejected: boolean): Observable<boolean> {
  return injector
    .get(MatDialog)
    .open<LoginDialog, LoginDialogData, boolean>(LoginDialog, { data: { rejected }, width: '360px' })
    .afterClosed()
    .pipe(map((ok) => ok === true));
}
