import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { PlaylistService } from '../../services/playlist.service';
import { TrackService } from '../../services/track.service';
import { PlayerService } from '../../services/player.service';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { Playlist } from '../../models/playlist.model';
import { Track } from '../../models/track.model';
import { formatDurata, formatDurataTotale } from '../../utils/format';

// Dettaglio di una playlist: brani in ordine, ascolto, riordino, aggiunta dalla libreria
@Component({
  selector: 'app-playlist-detail',
  imports: [FormsModule, RouterLink, NavbarComponent],
  templateUrl: './playlist-detail.component.html'
})
export class PlaylistDetailComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private playlistService = inject(PlaylistService);
  private trackService = inject(TrackService);
  readonly player = inject(PlayerService);

  playlist = signal<Playlist | null>(null);
  libreria = signal<Track[]>([]);
  caricamento = signal(true);
  errore = signal('');
  idInAggiunta = signal<number | null>(null);

  // Modifica nome e descrizione
  inModifica = signal(false);
  salvataggio = signal(false);
  erroreModifica = signal('');
  nome = '';
  descrizione = '';

  // I brani della playlist, in ordine
  brani = computed(() => this.playlist()?.tracks ?? []);

  durataTotale = computed(() =>
    this.brani().reduce((totale, b) => totale + (b.durationSeconds ?? 0), 0)
  );

  // I brani della libreria che non sono ancora in questa playlist
  disponibili = computed(() => {
    const giaDentro = new Set(this.brani().map(b => b.id));
    return this.libreria().filter(b => !giaDentro.has(b.id));
  });

  readonly formatDurata = formatDurata;
  readonly formatDurataTotale = formatDurataTotale;

  private id = 0;

  private get origine(): string {
    return `playlist-${this.id}`;
  }

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isInteger(id) || id <= 0) {
      this.router.navigate(['/playlists']);
      return;
    }
    this.id = id;

    this.playlistService.get(id).subscribe({
      next: (playlist) => {
        this.playlist.set(playlist);
        this.caricamento.set(false);
      },
      error: (err) => {
        this.errore.set(err.status === 404 ? 'Playlist non trovata' : 'Impossibile caricare la playlist');
        this.caricamento.set(false);
      }
    });

    this.trackService.list().subscribe({
      next: (brani) => this.libreria.set(brani),
      error: () => this.errore.set('Impossibile caricare la libreria')
    });
  }

  // ----- Ascolto -----

  riproduci(brano: Track): void {
    this.player.riproduci(brano, this.brani(), this.origine);
  }

  riproduciTutta(): void {
    const primo = this.brani()[0];
    if (primo) {
      this.riproduci(primo);
    }
  }

  // ----- Brani della playlist -----

  aggiungi(brano: Track): void {
    this.errore.set('');
    this.idInAggiunta.set(brano.id);

    this.playlistService.addTrack(this.id, brano.id).subscribe({
      next: (aggiornata) => {
        this.playlist.set(aggiornata);
        this.player.aggiornaCoda(this.brani(), this.origine);
        this.idInAggiunta.set(null);
      },
      error: (err) => {
        this.errore.set(err.error?.errore ?? 'Impossibile aggiungere il brano');
        this.idInAggiunta.set(null);
      }
    });
  }

  // Toglie il brano dalla playlist: resta nella libreria
  rimuovi(brano: Track): void {
    this.errore.set('');

    this.playlistService.removeTrack(this.id, brano.id).subscribe({
      next: () => {
        this.playlist.update(p =>
          p ? { ...p, tracks: (p.tracks ?? []).filter(b => b.id !== brano.id) } : p
        );
        this.player.aggiornaCoda(this.brani(), this.origine);
      },
      error: (err) => this.errore.set(err.error?.errore ?? 'Impossibile rimuovere il brano')
    });
  }

  // Sposta un brano su (-1) o giu' (+1)
  sposta(indice: number, direzione: -1 | 1): void {
    const p = this.playlist();
    const brani = p?.tracks;
    const destinazione = indice + direzione;
    if (!p || !brani || destinazione < 0 || destinazione >= brani.length) {
      return;
    }

    const nuovoOrdine = [...brani];
    [nuovoOrdine[indice], nuovoOrdine[destinazione]] = [nuovoOrdine[destinazione], nuovoOrdine[indice]];

    // Aggiorno subito lo schermo, poi lo comunico al server
    this.playlist.set({ ...p, tracks: nuovoOrdine });
    this.player.aggiornaCoda(nuovoOrdine, this.origine);

    this.playlistService.reorder(p.id, nuovoOrdine.map(b => b.id)).subscribe({
      error: () => {
        this.errore.set('Impossibile salvare il nuovo ordine');
        this.ricarica();
      }
    });
  }

  // ----- Modifica / elimina la playlist -----

  modifica(): void {
    const p = this.playlist();
    if (!p) {
      return;
    }
    this.nome = p.name;
    this.descrizione = p.description ?? '';
    this.erroreModifica.set('');
    this.inModifica.set(true);
  }

  annullaModifica(): void {
    this.inModifica.set(false);
  }

  salva(): void {
    this.erroreModifica.set('');

    if (!this.nome.trim()) {
      this.erroreModifica.set('Il nome non può essere vuoto!');
      return;
    }

    this.salvataggio.set(true);
    this.playlistService.update(this.id, this.nome, this.descrizione).subscribe({
      next: (aggiornata) => {
        // La risposta non contiene i brani: cambio solo nome e descrizione
        this.playlist.update(p =>
          p ? { ...p, name: aggiornata.name, description: aggiornata.description } : p
        );
        this.inModifica.set(false);
        this.salvataggio.set(false);
      },
      error: (err) => {
        this.erroreModifica.set(err.error?.errore ?? 'Salvataggio non riuscito');
        this.salvataggio.set(false);
      }
    });
  }

  eliminaPlaylist(): void {
    const p = this.playlist();
    if (!p || !confirm(`Eliminare la playlist "${p.name}"? I brani restano nella libreria.`)) {
      return;
    }

    this.playlistService.delete(p.id).subscribe({
      next: () => this.router.navigate(['/playlists']),
      error: () => this.errore.set('Impossibile eliminare la playlist')
    });
  }

  private ricarica(): void {
    this.playlistService.get(this.id).subscribe({
      next: (playlist) => this.playlist.set(playlist)
    });
  }
}
