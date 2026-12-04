import { Injectable, computed, inject, signal } from '@angular/core';
import { Subscription } from 'rxjs';
import { Track } from '../models/track.model';
import { TrackService } from './track.service';

// Player unico per tutta l'app: la musica continua anche quando cambi pagina.
// Tiene una "coda" di brani (la libreria o una playlist): finito un brano parte il successivo.
@Injectable({ providedIn: 'root' })
export class PlayerService {
  private trackService = inject(TrackService);

  // L'elemento <audio> vive qui e non in una pagina; PlayerComponent lo mostra in fondo allo schermo
  readonly audio = new Audio();

  readonly corrente = signal<Track | null>(null);
  readonly idInCaricamento = signal<number | null>(null);
  readonly errore = signal('');

  private coda = signal<Track[]>([]);
  private indice = signal(-1);
  // Da dove arriva la coda ("libreria", "playlist-5"...): serve ad aggiornarla solo quando cambia la lista giusta
  private origine = '';

  readonly haPrecedente = computed(() => this.indice() > 0);
  readonly haSuccessivo = computed(() => this.indice() >= 0 && this.indice() < this.coda().length - 1);

  private audioUrl: string | null = null;
  private richiesta: Subscription | null = null;

  constructor() {
    this.audio.controls = true;
    // Finito un brano, parte il successivo della coda (se c'e')
    this.audio.addEventListener('ended', () => this.successivo());
  }

  // Riproduce un brano. Con "coda" i brani successivi partono da soli, in ordine.
  riproduci(brano: Track, coda: Track[] = [brano], origine = ''): void {
    const i = coda.findIndex(b => b.id === brano.id);
    this.coda.set(i >= 0 ? coda : [brano]);
    this.indice.set(i >= 0 ? i : 0);
    this.origine = origine;
    this.carica(brano);
  }

  successivo(): void {
    if (!this.haSuccessivo()) {
      return;
    }
    this.indice.update(i => i + 1);
    this.carica(this.coda()[this.indice()]);
  }

  precedente(): void {
    if (!this.haPrecedente()) {
      return;
    }
    this.indice.update(i => i - 1);
    this.carica(this.coda()[this.indice()]);
  }

  // Da chiamare quando la lista da cui si sta riproducendo cambia (brano aggiunto, tolto, spostato)
  aggiornaCoda(coda: Track[], origine: string): void {
    if (origine !== this.origine || !this.corrente()) {
      return;
    }
    const i = coda.findIndex(b => b.id === this.corrente()?.id);
    if (i >= 0) {
      this.coda.set(coda);
      this.indice.set(i);
    } else {
      // Il brano in ascolto non e' piu' nella lista: finisce da solo e basta
      this.coda.set([this.corrente()!]);
      this.indice.set(0);
    }
  }

  // Da chiamare quando un brano viene eliminato dalla libreria
  branoEliminato(id: number): void {
    if (this.corrente()?.id === id) {
      this.ferma();
      return;
    }
    const idCorrente = this.corrente()?.id;
    const nuovaCoda = this.coda().filter(b => b.id !== id);
    this.coda.set(nuovaCoda);
    this.indice.set(nuovaCoda.findIndex(b => b.id === idCorrente));
  }

  ferma(): void {
    this.richiesta?.unsubscribe();
    this.richiesta = null;
    this.audio.pause();
    this.audio.removeAttribute('src');
    this.audio.load();
    this.liberaAudio();
    this.corrente.set(null);
    this.idInCaricamento.set(null);
    this.errore.set('');
    this.coda.set([]);
    this.indice.set(-1);
    this.origine = '';
  }

  private carica(brano: Track): void {
    this.errore.set('');
    this.idInCaricamento.set(brano.id);

    // Se clicchi in fretta su piu' brani, vale solo l'ultimo
    this.richiesta?.unsubscribe();
    this.richiesta = this.trackService.getAudio(brano.id).subscribe({
      next: (blob) => {
        this.liberaAudio();
        this.audioUrl = URL.createObjectURL(blob);
        this.audio.src = this.audioUrl;
        this.audio.play().catch(() => this.errore.set('Premi play per avviare il brano'));
        this.corrente.set(brano);
        this.idInCaricamento.set(null);
      },
      error: () => {
        this.errore.set('Impossibile riprodurre il brano');
        this.idInCaricamento.set(null);
      }
    });
  }

  // Libera la memoria occupata dall'ultimo brano scaricato
  private liberaAudio(): void {
    if (this.audioUrl) {
      URL.revokeObjectURL(this.audioUrl);
      this.audioUrl = null;
    }
  }
}
