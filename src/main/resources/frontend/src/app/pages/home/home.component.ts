import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { LogoComponent } from '../../components/logo/logo.component';
import { User } from '../../models/auth.model';

@Component({
  selector: 'app-home',
  imports: [DatePipe, LogoComponent],
  templateUrl: './home.component.html'
})
export class HomeComponent implements OnInit {
  private authService = inject(AuthService);
  private router = inject(Router);

  utente = signal<User | null>(null);

  // Chiama GET /api/auth/me: se il token e' scaduto o non valido il backend risponde 401
  ngOnInit(): void {
    this.authService.me().subscribe({
      next: (utente) => this.utente.set(utente),
      error: () => this.esci()
    });
  }

  esci(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
