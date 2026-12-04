import { AfterViewInit, Component, ElementRef, inject, viewChild } from '@angular/core';
import { PlayerService } from '../../services/player.service';

// Barra del player fissa in fondo, presente in app.html: resta visibile cambiando pagina
@Component({
  selector: 'app-player',
  templateUrl: './player.component.html'
})
export class PlayerComponent implements AfterViewInit {
  readonly player = inject(PlayerService);

  private host = viewChild.required<ElementRef<HTMLElement>>('host');

  // L'<audio> e' creato dal PlayerService: qui lo si appende nella pagina
  ngAfterViewInit(): void {
    this.host().nativeElement.appendChild(this.player.audio);
  }
}
