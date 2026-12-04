import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { PlayerComponent } from './components/player/player.component';

@Component({
  imports: [RouterOutlet, PlayerComponent],
  selector: 'app-root',
  templateUrl: './app.html',
})
export class App {}
