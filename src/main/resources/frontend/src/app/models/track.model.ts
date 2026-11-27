// Rispecchia TrackDTO del backend
export interface Track {
  id: number;
  title: string;
  artistName: string | null;
  albumName: string | null;
  durationSeconds: number | null;
  fileSizeBytes: number | null;
  originalFilename: string | null;
  status: string;
  createdAt: string;
}
