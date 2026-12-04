import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { PlaylistService } from '../../services/playlist.service';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { Playlist } from '../../models/playlist.model';
import { formatDurataTotale } from '../../utils/format';

// Elenco delle playlist dell'utente + modulo per crearne una nuova
@Component({
  selector: 'app-playlists',
  imports: [FormsModule, NavbarComponent],
  templateUrl: './playlists.component.html'
})
export class PlaylistsComponent implements OnInit {
  private playlistService = inject(PlaylistService);
  private router = inject(Router);

  playlists = signal<Playlist[]>([]);
  caricamento = signal(true);
  errore = signal('');

  // Modulo di creazione
  nome = '';
  descrizione = '';
  creazione = signal(false);
  erroreCreazione = signal('');

  readonly formatDurataTotale = formatDurataTotale;

  ngOnInit(): void {
    this.playlistService.list().subscribe({
      next: (playlists) => {
        this.playlists.set(playlists);
        this.caricamento.set(false);
      },
      error: () => {
        this.errore.set('Impossibile caricare le playlist');
        this.caricamento.set(false);
      }
    });
  }

  crea(): void {
    this.erroreCreazione.set('');

    if (!this.nome.trim()) {
      this.erroreCreazione.set('Dai un nome alla playlist!');
      return;
    }

    this.creazione.set(true);
    this.playlistService.create(this.nome, this.descrizione).subscribe({
      next: (playlist) => {
        // Si va subito nella playlist nuova, cosi' puoi riempirla
        this.creazione.set(false);
        this.router.navigate(['/playlists', playlist.id]);
      },
      error: (err) => {
        this.erroreCreazione.set(err.error?.errore ?? 'Creazione non riuscita');
        this.creazione.set(false);
      }
    });
  }

  apri(playlist: Playlist): void {
    this.router.navigate(['/playlists', playlist.id]);
  }

  elimina(playlist: Playlist): void {
    if (!confirm(`Eliminare la playlist "${playlist.name}"? I brani restano nella libreria.`)) {
      return;
    }

    this.playlistService.delete(playlist.id).subscribe({
      next: () => this.playlists.update(lista => lista.filter(p => p.id !== playlist.id)),
      error: () => this.errore.set('Impossibile eliminare la playlist')
    });
  }
}
