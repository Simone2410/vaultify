import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Track } from '../models/track.model';

const API_URL = 'http://localhost:8080/api/tracks';

// Unico punto del frontend che parla con TrackResource del backend
@Injectable({ providedIn: 'root' })
export class TrackService {
  private http = inject(HttpClient);

  list(): Observable<Track[]> {
    return this.http.get<Track[]>(API_URL);
  }

  // Il file viaggia come multipart/form-data: FormData imposta da solo l'header giusto
  upload(file: File, title: string, artist: string, album: string): Observable<Track> {
    const form = new FormData();
    form.append('file', file);
    form.append('title', title);
    form.append('artist', artist);
    form.append('album', album);
    return this.http.post<Track>(API_URL, form);
  }

  // Scarica l'MP3 come Blob. Serve perche' il tag <audio src> non puo' inviare il token:
  // con HttpClient l'interceptor lo aggiunge da solo.
  getAudio(id: number): Observable<Blob> {
    return this.http.get(`${API_URL}/${id}/audio`, { responseType: 'blob' });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/${id}`);
  }
}
