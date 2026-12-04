// 225 secondi -> "3:45"
export function formatDurata(secondi: number | null | undefined): string {
  if (secondi === null || secondi === undefined) {
    return '--:--';
  }
  const minuti = Math.floor(secondi / 60);
  const resto = secondi % 60;
  return `${minuti}:${resto.toString().padStart(2, '0')}`;
}

// Durata di un'intera playlist: 4320 secondi -> "1 h 12 min"
export function formatDurataTotale(secondi: number): string {
  const minutiTotali = Math.round(secondi / 60);
  if (minutiTotali < 60) {
    return `${minutiTotali} min`;
  }
  const ore = Math.floor(minutiTotali / 60);
  const minuti = minutiTotali % 60;
  return `${ore} h ${minuti} min`;
}

// 4200000 byte -> "4.0 MB"
export function formatDimensione(byte: number | null | undefined): string {
  if (byte === null || byte === undefined) {
    return '';
  }
  return `${(byte / (1024 * 1024)).toFixed(1)} MB`;
}
