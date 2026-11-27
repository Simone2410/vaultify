package vaultify.service.model;

import vaultify.persistence.entity.Track;

import java.time.LocalDateTime;

public class TrackDTO {

    // Dati in ingresso: i campi di testo del modulo di upload (tutti facoltativi)
    public static class NewTrackDTO {
        private String title;
        private String artist;
        private String album;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getArtist() { return artist; }
        public void setArtist(String artist) { this.artist = artist; }

        public String getAlbum() { return album; }
        public void setAlbum(String album) { this.album = album; }
    }

    private Long id;
    private String title;
    private String artistName;
    private String albumName;
    private Integer durationSeconds;
    private Long fileSizeBytes;
    private String originalFilename;
    private String status;
    private LocalDateTime createdAt;

    public TrackDTO(Long id, String title, String artistName, String albumName, Integer durationSeconds,
                    Long fileSizeBytes, String originalFilename, String status, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.artistName = artistName;
        this.albumName = albumName;
        this.durationSeconds = durationSeconds;
        this.fileSizeBytes = fileSizeBytes;
        this.originalFilename = originalFilename;
        this.status = status;
        this.createdAt = createdAt;
    }

    public static TrackDTO from(Track track) {
        return new TrackDTO(
                track.getId(),
                track.getTitle(),
                track.getArtistName(),
                track.getAlbumName(),
                track.getDurationSeconds(),
                track.getFileSizeBytes(),
                track.getOriginalFilename(),
                track.getStatus().name(),
                track.getCreatedAt()
        );
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getArtistName() { return artistName; }
    public void setArtistName(String artistName) { this.artistName = artistName; }

    public String getAlbumName() { return albumName; }
    public void setAlbumName(String albumName) { this.albumName = albumName; }

    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }

    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
