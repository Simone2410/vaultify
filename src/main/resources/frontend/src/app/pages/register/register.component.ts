import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { LogoComponent } from '../../components/logo/logo.component';

@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink, LogoComponent],
  templateUrl: './register.component.html'
})
export class RegisterComponent {
  private authService = inject(AuthService);

  username = '';
  email = '';
  password = '';
  confirmPassword = '';
  errore = signal('');
  messaggio = signal('');
  caricamento = signal(false);

  registrati(): void {
    this.errore.set('');
    this.messaggio.set('');
    this.caricamento.set(true);

    this.authService.register({
      username: this.username,
      email: this.email,
      password: this.password,
      confirmPassword: this.confirmPassword
    }).subscribe({
      next: (risposta) => {
        this.messaggio.set(risposta.messaggio);
        this.caricamento.set(false);
      },
      error: (err) => {
        this.errore.set(err.error?.errore ?? 'Impossibile contattare il server');
        this.caricamento.set(false);
      }
    });
  }
}
