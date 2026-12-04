import { Track } from './track.model';

// Rispecchia PlaylistDTO del backend.
// "tracks" e' presente solo nel dettaglio di una playlist, null nell'elenco.
export interface Playlist {
  id: number;
  name: string;
  description: string | null;
  trackCount: number;
  totalDurationSeconds: number;
  createdAt: string;
  tracks: Track[] | null;
}
