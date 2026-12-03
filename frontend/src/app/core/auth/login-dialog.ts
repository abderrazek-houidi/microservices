import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField, MatLabel } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { AuthService } from './auth.service';

export interface LoginDialogData {
  /** True when the previous credentials were rejected. */
  rejected: boolean;
}

/** Shown when the API Gateway answers 401 to a write request. */
@Component({
  selector: 'app-login-dialog',
  imports: [ReactiveFormsModule, MatDialogTitle, MatDialogContent, MatDialogActions, MatFormField, MatLabel, MatInput, MatButton],
  template: `
    <h2 mat-dialog-title>Log in</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content>
        <p>Changing data requires an account on the API Gateway.</p>
        @if (data.rejected) {
          <p class="error">Wrong username or password.</p>
        }
        <mat-form-field>
          <mat-label>Username</mat-label>
          <input matInput formControlName="username" autocomplete="username" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Password</mat-label>
          <input matInput type="password" formControlName="password" autocomplete="current-password" cdkFocusInitial />
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" (click)="ref.close(false)">Cancel</button>
        <button mat-flat-button type="submit" [disabled]="form.invalid">Log in</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    mat-dialog-content { display: grid; gap: 4px; min-width: 280px; }
    .error { color: var(--mat-sys-error); margin: 0 0 8px; }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginDialog {
  protected readonly ref = inject(MatDialogRef<LoginDialog, boolean>);
  protected readonly data = inject<LoginDialogData>(MAT_DIALOG_DATA);
  private readonly auth = inject(AuthService);

  protected readonly form = new FormGroup({
    username: new FormControl('admin', { nonNullable: true, validators: Validators.required }),
    password: new FormControl('', { nonNullable: true, validators: Validators.required }),
  });

  protected submit(): void {
    if (this.form.invalid) return;
    const { username, password } = this.form.getRawValue();
    this.auth.login(username, password);
    this.ref.close(true);
  }
}
