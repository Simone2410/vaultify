import { Component, ElementRef, OnDestroy, OnInit, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { TrackService } from '../../services/track.service';
import { LogoComponent } from '../../components/logo/logo.component';
import { Track } from '../../models/track.model';
import { User } from '../../models/auth.model';

// Pagina principale: la libreria dei brani dell'utente
@Component({
  selector: 'app-home',
  imports: [FormsModule, LogoComponent],
  templateUrl: './home.component.html'
})
export class HomeComponent implements OnInit, OnDestroy {
  private authService = inject(AuthService);
  private trackService = inject(TrackService);
  private router = inject(Router);

  // Riferimenti agli elementi HTML (#fileInput e #player nel template)
  fileInput = viewChild<ElementRef<HTMLInputElement>>('fileInput');
  player = viewChild<ElementRef<HTMLAudioElement>>('player');

  utente = signal<User | null>(null);
  brani = signal<Track[]>([]);
  caricamentoLista = signal(true);
  erroreLista = signal('');

  // Modulo di upload
  file: File | null = null;
  title = '';
  artist = '';
  album = '';
  caricamentoUpload = signal(false);
  erroreUpload = signal('');
  messaggioUpload = signal('');

  // Player
  inRiproduzione = signal<Track | null>(null);
  idInCaricamento = signal<number | null>(null);
  erroreAudio = signal('');
  private audioUrl: string | null = null;

  ngOnInit(): void {
    this.authService.me().subscribe({
      next: (utente) => this.utente.set(utente),
      error: () => this.esci()
    });

    this.trackService.list().subscribe({
      next: (brani) => {
        this.brani.set(brani);
        this.caricamentoLista.set(false);
      },
      error: () => {
        this.erroreLista.set('Impossibile caricare i brani');
        this.caricamentoLista.set(false);
      }
    });
  }

  ngOnDestroy(): void {
    this.liberaAudio();
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.file = input.files && input.files.length > 0 ? input.files[0] : null;
  }

  carica(): void {
    this.erroreUpload.set('');
    this.messaggioUpload.set('');

    if (!this.file) {
      this.erroreUpload.set('Seleziona un file MP3!');
      return;
    }

    this.caricamentoUpload.set(true);
    this.trackService.upload(this.file, this.title, this.artist, this.album).subscribe({
      next: (brano) => {
        // Il nuovo brano va in cima alla lista
        this.brani.update(lista => [brano, ...lista]);
        this.messaggioUpload.set(`"${brano.title}" aggiunto alla libreria`);
        this.resetModulo();
        this.caricamentoUpload.set(false);
      },
      error: (err) => {
        this.erroreUpload.set(err.error?.errore ?? 'Caricamento non riuscito');
        this.caricamentoUpload.set(false);
      }
    });
  }

  riproduci(brano: Track): void {
    this.erroreAudio.set('');
    this.idInCaricamento.set(brano.id);

    this.trackService.getAudio(brano.id).subscribe({
      next: (blob) => {
        this.liberaAudio();
        this.audioUrl = URL.createObjectURL(blob);

        const audio = this.player()?.nativeElement;
        if (audio) {
          audio.src = this.audioUrl;
          audio.play().catch(() => this.erroreAudio.set('Premi play per avviare il brano'));
        }
        this.inRiproduzione.set(brano);
        this.idInCaricamento.set(null);
      },
      error: () => {
        this.erroreAudio.set('Impossibile riprodurre il brano');
        this.idInCaricamento.set(null);
      }
    });
  }

  elimina(brano: Track): void {
    if (!confirm(`Eliminare "${brano.title}"?`)) {
      return;
    }

    this.trackService.delete(brano.id).subscribe({
      next: () => {
        this.brani.update(lista => lista.filter(b => b.id !== brano.id));
        if (this.inRiproduzione()?.id === brano.id) {
          this.fermaPlayer();
        }
      },
      error: () => this.erroreLista.set('Impossibile eliminare il brano')
    });
  }

  esci(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  // 225 secondi -> "3:45"
  formatDurata(secondi: number | null): string {
    if (secondi === null || secondi === undefined) {
      return '--:--';
    }
    const minuti = Math.floor(secondi / 60);
    const resto = secondi % 60;
    return `${minuti}:${resto.toString().padStart(2, '0')}`;
  }

  // 4200000 byte -> "4.0 MB"
  formatDimensione(byte: number | null): string {
    if (byte === null || byte === undefined) {
      return '';
    }
    return `${(byte / (1024 * 1024)).toFixed(1)} MB`;
  }

  private resetModulo(): void {
    this.file = null;
    this.title = '';
    this.artist = '';
    this.album = '';
    const input = this.fileInput();
    if (input) {
      input.nativeElement.value = '';
    }
  }

  private fermaPlayer(): void {
    const audio = this.player()?.nativeElement;
    if (audio) {
      audio.pause();
      audio.removeAttribute('src');
      audio.load();
    }
    this.liberaAudio();
    this.inRiproduzione.set(null);
  }

  // Libera la memoria occupata dall'ultimo brano scaricato
  private liberaAudio(): void {
    if (this.audioUrl) {
      URL.revokeObjectURL(this.audioUrl);
      this.audioUrl = null;
    }
  }
}
