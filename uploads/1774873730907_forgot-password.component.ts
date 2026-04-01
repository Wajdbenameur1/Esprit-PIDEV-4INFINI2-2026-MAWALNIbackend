// src/app/user/forgot-password/forgot-password.component.ts
import { Component } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';

@Component({
  selector: 'app-forgot-password',
  templateUrl: './forgot-password.component.html',
  styleUrls: ['./forgot-password.component.scss']
})
export class ForgotPasswordComponent {

  email       = '';
  isLoading   = false;
  successMsg  = '';
  errorMsg    = '';

  private apiUrl = 'http://localhost:8082/api/auth';

  constructor(private http: HttpClient, private router: Router) {}

  onSubmit(): void {
    if (!this.email.trim()) {
      this.errorMsg = 'Veuillez saisir votre email.';
      return;
    }

    this.isLoading  = true;
    this.errorMsg   = '';
    this.successMsg = '';

    this.http.post<any>(`${this.apiUrl}/forgot-password`, { email: this.email.trim() })
      .subscribe({
        next: (res) => {
          this.isLoading  = false;
          this.successMsg = res.message;
        },
        error: () => {
          this.isLoading  = false;
          this.successMsg = 'Si un compte existe avec cet email, un lien a été envoyé.';
        }
      });
  }

  goToLogin(): void {
    this.router.navigate(['/auth/login']);
  }
}