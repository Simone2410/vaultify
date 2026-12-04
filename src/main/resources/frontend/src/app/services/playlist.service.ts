import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Playlist } from '../models/playlist.model';

const API_URL = 'http://localhost:8080/api/playlists';

// Unico punto del frontend che parla con PlaylistResource del backend
@Injectable({ providedIn: 'root' })
export class PlaylistService {
  private http = inject(HttpClient);

  list(): Observable<Playlist[]> {
    return this.http.get<Playlist[]>(API_URL);
  }

  // Dettaglio: la playlist con i suoi brani in ordine
  get(id: number): Observable<Playlist> {
    return this.http.get<Playlist>(`${API_URL}/${id}`);
  }

  create(name: string, description: string): Observable<Playlist> {
    return this.http.post<Playlist>(API_URL, { name, description });
  }

  update(id: number, name: string, description: string): Observable<Playlist> {
    return this.http.put<Playlist>(`${API_URL}/${id}`, { name, description });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/${id}`);
  }

  // Restituisce la playlist aggiornata (con i brani)
  addTrack(playlistId: number, trackId: number): Observable<Playlist> {
    return this.http.post<Playlist>(`${API_URL}/${playlistId}/tracks`, { trackId });
  }

  removeTrack(playlistId: number, trackId: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/${playlistId}/tracks/${trackId}`);
  }

  // trackIds: gli id di tutti i brani della playlist, nel nuovo ordine
  reorder(playlistId: number, trackIds: number[]): Observable<Playlist> {
    return this.http.put<Playlist>(`${API_URL}/${playlistId}/tracks/order`, { trackIds });
  }
}
