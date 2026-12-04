import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { PlayerService } from '../../services/player.service';
import { LogoComponent } from '../logo/logo.component';
import { User } from '../../models/auth.model';

// Intestazione comune alle pagine: logo, menu (Libreria / Playlist), utente e pulsante Esci
@Component({
  selector: 'app-navbar',
  imports: [RouterLink, RouterLinkActive, LogoComponent],
  templateUrl: './navbar.component.html'
})
export class NavbarComponent implements OnInit {
  private authService = inject(AuthService);
  private player = inject(PlayerService);
  private router = inject(Router);

  utente = signal<User | null>(null);

  ngOnInit(): void {
    this.authService.me().subscribe({
      next: (utente) => this.utente.set(utente),
      error: () => this.esci()
    });
  }

  esci(): void {
    this.player.ferma();
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
