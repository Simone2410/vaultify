package vaultify.service.model;

import vaultify.persistence.entity.Playlist;
import vaultify.persistence.entity.PlaylistTrack;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class PlaylistDTO {

    // Dati in ingresso per creare o rinominare una playlist
    public static class NewPlaylistDTO {
        private String name;
        private String description;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    // Dati in ingresso per aggiungere un brano a una playlist
    public static class AddTrackDTO {
        private Long trackId;

        public Long getTrackId() { return trackId; }
        public void setTrackId(Long trackId) { this.trackId = trackId; }
    }

    // Dati in ingresso per riordinare: gli id dei brani nel nuovo ordine
    public static class ReorderDTO {
        private List<Long> trackIds;

        public List<Long> getTrackIds() { return trackIds; }
        public void setTrackIds(List<Long> trackIds) { this.trackIds = trackIds; }
    }

    private Long id;
    private String name;
    private String description;
    private int trackCount;
    private int totalDurationSeconds;
    private LocalDateTime createdAt;
    // Presente solo nel dettaglio di una playlist, null nell'elenco
    private List<TrackDTO> tracks;

    public PlaylistDTO(Long id, String name, String description, int trackCount, int totalDurationSeconds,
                       LocalDateTime createdAt, List<TrackDTO> tracks) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.trackCount = trackCount;
        this.totalDurationSeconds = totalDurationSeconds;
        this.createdAt = createdAt;
        this.tracks = tracks;
    }

    // Versione per l'elenco: senza i brani
    public static PlaylistDTO from(Playlist playlist) {
        return build(playlist, false);
    }

    // Versione per il dettaglio: con i brani, in ordine di posizione
    public static PlaylistDTO fromWithTracks(Playlist playlist) {
        return build(playlist, true);
    }

    private static PlaylistDTO build(Playlist playlist, boolean withTracks) {
        List<PlaylistTrack> items = playlist.getPlaylistTracks().stream()
                .sorted(Comparator.comparing(PlaylistTrack::getPosition))
                .toList();

        int totalDuration = items.stream()
                .map(pt -> pt.getTrack().getDurationSeconds())
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();

        List<TrackDTO> tracks = withTracks
                ? items.stream().map(pt -> TrackDTO.from(pt.getTrack())).toList()
                : null;

        return new PlaylistDTO(
                playlist.getId(),
                playlist.getName(),
                playlist.getDescription(),
                items.size(),
                totalDuration,
                playlist.getCreatedAt(),
                tracks
        );
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getTrackCount() { return trackCount; }
    public void setTrackCount(int trackCount) { this.trackCount = trackCount; }

    public int getTotalDurationSeconds() { return totalDurationSeconds; }
    public void setTotalDurationSeconds(int totalDurationSeconds) { this.totalDurationSeconds = totalDurationSeconds; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<TrackDTO> getTracks() { return tracks; }
    public void setTracks(List<TrackDTO> tracks) { this.tracks = tracks; }
}