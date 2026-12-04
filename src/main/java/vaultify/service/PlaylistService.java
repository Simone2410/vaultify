package vaultify.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import vaultify.persistence.entity.Playlist;
import vaultify.persistence.entity.PlaylistTrack;
import vaultify.persistence.entity.Track;
import vaultify.persistence.entity.User;
import vaultify.persistence.repository.PlaylistRepository;
import vaultify.persistence.repository.TrackRepository;
import vaultify.persistence.repository.UserRepository;
import vaultify.service.model.PlaylistDTO;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class PlaylistService {

    private final PlaylistRepository playlistRepository;
    private final TrackRepository trackRepository;
    private final UserRepository userRepository;

    public PlaylistService(PlaylistRepository playlistRepository,
                           TrackRepository trackRepository,
                           UserRepository userRepository) {
        this.playlistRepository = playlistRepository;
        this.trackRepository = trackRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public List<PlaylistDTO> listByUser(String username) {
        User user = findUser(username);
        return playlistRepository.findByUserId(user.getId())
                .stream()
                .map(PlaylistDTO::from)
                .toList();
    }

    @Transactional
    public PlaylistDTO get(Long id, String username) {
        User user = findUser(username);
        return PlaylistDTO.fromWithTracks(findPlaylist(id, user.getId()));
    }

    @Transactional
    public PlaylistDTO create(String username, PlaylistDTO.NewPlaylistDTO dto) {
        User user = findUser(username);
        String name = cleanName(dto);

        Playlist playlist = new Playlist(user, name, cleanDescription(dto.getDescription()));
        playlistRepository.persist(playlist);
        return PlaylistDTO.from(playlist);
    }

    @Transactional
    public PlaylistDTO update(Long id, String username, PlaylistDTO.NewPlaylistDTO dto) {
        User user = findUser(username);
        Playlist playlist = findPlaylist(id, user.getId());
        String name = cleanName(dto);

        playlist.setName(name);
        playlist.setDescription(cleanDescription(dto.getDescription()));
        return PlaylistDTO.from(playlist);
    }

    // Elimina la playlist (e le righe di playlist_tracks), ma NON i brani: restano nella libreria
    @Transactional
    public void delete(Long id, String username) {
        User user = findUser(username);
        Playlist playlist = findPlaylist(id, user.getId());
        playlistRepository.delete(playlist);
    }

    @Transactional
    public PlaylistDTO addTrack(Long playlistId, Long trackId, String username) {
        User user = findUser(username);
        Playlist playlist = findPlaylist(playlistId, user.getId());

        if (trackId == null) {
            throw errore(Response.Status.BAD_REQUEST, "Indica il brano da aggiungere!");
        }

        // Il brano deve essere dell'utente loggato
        Track track = trackRepository.findByIdAndUserId(trackId, user.getId())
                .orElseThrow(() -> errore(Response.Status.NOT_FOUND, "Brano non trovato!"));

        // La chiave primaria e' (playlist_id, track_id): un brano puo' stare una sola volta in una playlist
        boolean giaPresente = playlist.getPlaylistTracks().stream()
                .anyMatch(pt -> pt.getId().getTrackId().equals(trackId));
        if (giaPresente) {
            throw errore(Response.Status.CONFLICT, "Il brano è già in questa playlist!");
        }

        // Va in fondo alla playlist
        int prossimaPosizione = playlist.getPlaylistTracks().stream()
                .mapToInt(PlaylistTrack::getPosition)
                .max()
                .orElse(-1) + 1;

        PlaylistTrack playlistTrack = new PlaylistTrack(playlist, track, prossimaPosizione);
        playlistRepository.getEntityManager().persist(playlistTrack);
        playlist.getPlaylistTracks().add(playlistTrack);

        return PlaylistDTO.fromWithTracks(playlist);
    }

    @Transactional
    public void removeTrack(Long playlistId, Long trackId, String username) {
        User user = findUser(username);
        Playlist playlist = findPlaylist(playlistId, user.getId());

        // orphanRemoval: togliendolo dalla lista, la riga in playlist_tracks viene cancellata
        boolean rimosso = playlist.getPlaylistTracks()
                .removeIf(pt -> pt.getId().getTrackId().equals(trackId));
        if (!rimosso) {
            throw errore(Response.Status.NOT_FOUND, "Il brano non è in questa playlist!");
        }

        // Rinumero le posizioni (0, 1, 2...) per non lasciare buchi
        int posizione = 0;
        for (PlaylistTrack pt : playlist.getPlaylistTracks()) {
            pt.setPosition(posizione++);
        }
    }

    // Il client manda gli id dei brani nel nuovo ordine: devono essere esattamente quelli della playlist
    @Transactional
    public PlaylistDTO reorder(Long playlistId, String username, PlaylistDTO.ReorderDTO dto) {
        User user = findUser(username);
        Playlist playlist = findPlaylist(playlistId, user.getId());

        Map<Long, PlaylistTrack> perBrano = new HashMap<>();
        for (PlaylistTrack pt : playlist.getPlaylistTracks()) {
            perBrano.put(pt.getId().getTrackId(), pt);
        }

        List<Long> ids = dto == null ? null : dto.getTrackIds();
        if (ids == null || ids.size() != perBrano.size() || !new HashSet<>(ids).equals(perBrano.keySet())) {
            throw errore(Response.Status.BAD_REQUEST, "L'ordine dei brani non è valido!");
        }

        for (int i = 0; i < ids.size(); i++) {
            perBrano.get(ids.get(i)).setPosition(i);
        }
        return PlaylistDTO.fromWithTracks(playlist);
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> errore(Response.Status.NOT_FOUND, "Utente non trovato!"));
    }

    private Playlist findPlaylist(Long id, Long userId) {
        return playlistRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> errore(Response.Status.NOT_FOUND, "Playlist non trovata!"));
    }

    private String cleanName(PlaylistDTO.NewPlaylistDTO dto) {
        if (dto == null || dto.getName() == null || dto.getName().isBlank()) {
            throw errore(Response.Status.BAD_REQUEST, "Il nome della playlist è obbligatorio!");
        }
        return cut(dto.getName().strip(), 100);
    }

    private String cleanDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return cut(description.strip(), 500);
    }

    private String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    // Errore con il corpo { "errore": "..." }: e' il formato che il frontend legge (err.error.errore)
    private WebApplicationException errore(Response.Status status, String messaggio) {
        return new WebApplicationException(
                Response.status(status)
                        .type(MediaType.APPLICATION_JSON)
                        .entity(Map.of("errore", messaggio))
                        .build());
    }
}