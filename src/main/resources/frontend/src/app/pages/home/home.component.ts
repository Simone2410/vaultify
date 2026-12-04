import { Component, ElementRef, OnInit, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TrackService } from '../../services/track.service';
import { PlaylistService } from '../../services/playlist.service';
import { PlayerService } from '../../services/player.service';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { Track } from '../../models/track.model';
import { Playlist } from '../../models/playlist.model';
import { formatDimensione, formatDurata } from '../../utils/format';

// Pagina principale: la libreria dei brani dell'utente.
// Il player ora e' condiviso (PlayerService + <app-player> in app.html), cosi' la musica
// non si interrompe quando si passa alle playlist.
@Component({
  selector: 'app-home',
  imports: [FormsModule, NavbarComponent],
  templateUrl: './home.component.html'
})
export class HomeComponent implements OnInit {
  private trackService = inject(TrackService);
  private playlistService = inject(PlaylistService);
  readonly player = inject(PlayerService);

  // Riferimento all'elemento HTML #fileInput nel template
  fileInput = viewChild<ElementRef<HTMLInputElement>>('fileInput');

  brani = signal<Track[]>([]);
  playlists = signal<Playlist[]>([]);
  caricamentoLista = signal(true);
  erroreLista = signal('');
  messaggioLista = signal('');

  // Modulo di upload
  file: File | null = null;
  title = '';
  artist = '';
  album = '';
  caricamentoUpload = signal(false);
  erroreUpload = signal('');
  messaggioUpload = signal('');

  readonly formatDurata = formatDurata;
  readonly formatDimensione = formatDimensione;

  ngOnInit(): void {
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

    // Servono per il menu "+ Playlist" accanto a ogni brano
    this.playlistService.list().subscribe({
      next: (playlists) => this.playlists.set(playlists),
      error: () => this.playlists.set([])
    });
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
        this.player.aggiornaCoda(this.brani(), 'libreria');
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

  // Ascolta il brano; finito questo, partono in ordine i successivi della libreria
  riproduci(brano: Track): void {
    this.player.riproduci(brano, this.brani(), 'libreria');
  }

  // Menu "+ Playlist": aggiunge il brano alla playlist scelta
  aggiungiAPlaylist(brano: Track, event: Event): void {
    const select = event.target as HTMLSelectElement;
    const playlistId = Number(select.value);
    select.value = '';
    if (!playlistId) {
      return;
    }

    this.erroreLista.set('');
    this.messaggioLista.set('');

    const playlist = this.playlists().find(p => p.id === playlistId);
    this.playlistService.addTrack(playlistId, brano.id).subscribe({
      next: () => this.messaggioLista.set(`"${brano.title}" aggiunto a "${playlist?.name}"`),
      error: (err) =>
        this.erroreLista.set(err.error?.errore ?? 'Impossibile aggiungere il brano alla playlist')
    });
  }

  elimina(brano: Track): void {
    if (!confirm(`Eliminare "${brano.title}"? Sparirà anche dalle playlist.`)) {
      return;
    }

    this.erroreLista.set('');
    this.messaggioLista.set('');

    this.trackService.delete(brano.id).subscribe({
      next: () => {
        this.brani.update(lista => lista.filter(b => b.id !== brano.id));
        this.player.branoEliminato(brano.id);
      },
      error: () => this.erroreLista.set('Impossibile eliminare il brano')
    });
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
}
