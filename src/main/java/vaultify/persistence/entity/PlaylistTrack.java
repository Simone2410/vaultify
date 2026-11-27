package vaultify.persistence.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Tabella di collegamento playlist <-> brano.
// E' una entity (e non un semplice @ManyToMany) perche' ha colonne proprie: position e added_at.
@Entity
@Table(name = "playlist_tracks")
public class PlaylistTrack {

    @EmbeddedId
    private PlaylistTrackId id = new PlaylistTrackId();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("playlistId")
    @JoinColumn(name = "playlist_id", nullable = false)
    private Playlist playlist;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("trackId")
    @JoinColumn(name = "track_id", nullable = false)
    private Track track;

    @Column(nullable = false)
    private Integer position = 0;

    @Column(name = "added_at", nullable = false, updatable = false)
    private LocalDateTime addedAt;

    public PlaylistTrack() {
    }

    public PlaylistTrack(Playlist playlist, Track track, Integer position) {
        this.playlist = playlist;
        this.track = track;
        this.position = position;
        this.id = new PlaylistTrackId(playlist.getId(), track.getId());
    }

    @PrePersist
    void onCreate() {
        if (addedAt == null) {
            addedAt = LocalDateTime.now();
        }
    }

    public PlaylistTrackId getId() { return id; }
    public void setId(PlaylistTrackId id) { this.id = id; }

    public Playlist getPlaylist() { return playlist; }
    public void setPlaylist(Playlist playlist) { this.playlist = playlist; }

    public Track getTrack() { return track; }
    public void setTrack(Track track) { this.track = track; }

    public Integer getPosition() { return position; }
    public void setPosition(Integer position) { this.position = position; }

    public LocalDateTime getAddedAt() { return addedAt; }
    public void setAddedAt(LocalDateTime addedAt) { this.addedAt = addedAt; }
}
