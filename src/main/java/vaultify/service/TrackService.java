package vaultify.service;

import com.mpatric.mp3agic.ID3v1;
import com.mpatric.mp3agic.ID3v2;
import com.mpatric.mp3agic.Mp3File;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.InternalServerErrorException;
import jakarta.ws.rs.NotFoundException;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import vaultify.persistence.entity.Track;
import vaultify.persistence.entity.TrackStatus;
import vaultify.persistence.entity.User;
import vaultify.persistence.repository.TrackRepository;
import vaultify.persistence.repository.UserRepository;
import vaultify.service.model.TrackDTO;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class TrackService {

    private static final Logger LOG = Logger.getLogger(TrackService.class);

    private final TrackRepository trackRepository;
    private final UserRepository userRepository;

    @ConfigProperty(name = "vaultify.storage.path", defaultValue = "./data/music")
    String storagePath;

    public TrackService(TrackRepository trackRepository, UserRepository userRepository) {
        this.trackRepository = trackRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public List<TrackDTO> listByUser(String username) {
        User user = findUser(username);
        return trackRepository.findByUserId(user.getId())
                .stream()
                .map(TrackDTO::from)
                .toList();
    }

    // Controlli sul file prima di salvarlo: restituisce il messaggio d'errore, oppure vuoto se e' tutto ok
    public Optional<String> validateFile(String originalFilename, long size) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return Optional.of("Seleziona un file MP3!");
        }
        if (!originalFilename.toLowerCase().endsWith(".mp3")) {
            return Optional.of("Sono ammessi solo file MP3!");
        }
        if (size <= 0) {
            return Optional.of("Il file è vuoto!");
        }
        return Optional.empty();
    }

    @Transactional
    public TrackDTO addTrack(String username, TrackDTO.NewTrackDTO dto, Path tempFile, String originalFilename) {
        User user = findUser(username);

        // 1. Copio il file nella cartella dei brani, con un nome casuale
        String savedName = UUID.randomUUID() + ".mp3";
        Path dest = Paths.get(storagePath).resolve(savedName);
        try {
            Files.createDirectories(dest.getParent());
            Files.copy(tempFile, dest, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.error("Errore nel salvataggio del file audio", e);
            throw new InternalServerErrorException("Errore nel salvataggio del file!");
        }

        // 2. Titolo, artista, album: prima quello che scrive l'utente, poi i tag del file
        String title = dto.getTitle();
        String artist = dto.getArtist();
        String album = dto.getAlbum();
        Integer duration = null;

        try {
            Mp3File mp3 = new Mp3File(dest.toString());
            duration = (int) mp3.getLengthInSeconds();

            if (mp3.hasId3v2Tag()) {
                ID3v2 tag = mp3.getId3v2Tag();
                if (isBlank(title)) title = tag.getTitle();
                if (isBlank(artist)) artist = tag.getArtist();
                if (isBlank(album)) album = tag.getAlbum();
            } else if (mp3.hasId3v1Tag()) {
                ID3v1 tag = mp3.getId3v1Tag();
                if (isBlank(title)) title = tag.getTitle();
                if (isBlank(artist)) artist = tag.getArtist();
                if (isBlank(album)) album = tag.getAlbum();
            }
        } catch (Exception e) {
            // File senza tag o non leggibile da mp3agic: non e' un errore, si va avanti senza
            LOG.warn("Impossibile leggere i tag del file " + originalFilename + ": " + e.getMessage());
        }

        // Se non c'e' nessun titolo si usa il nome del file senza ".mp3"
        if (isBlank(title)) {
            title = originalFilename.substring(0, originalFilename.length() - 4);
        }

        // 3. Salvo la riga nel database
        try {
            Track track = new Track(user, cut(title.strip(), 255));
            track.setArtistName(isBlank(artist) ? null : cut(artist.strip(), 255));
            track.setAlbumName(isBlank(album) ? null : cut(album.strip(), 255));
            track.setAudioPath(savedName);
            track.setOriginalFilename(cut(originalFilename, 255));
            track.setOriginalFormat("mp3");
            track.setDurationSeconds(duration);
            track.setFileSizeBytes(Files.size(dest));
            track.setStatus(TrackStatus.READY);

            trackRepository.persist(track);
            return TrackDTO.from(track);
        } catch (IOException | RuntimeException e) {
            deleteFileQuietly(dest);
            LOG.error("Errore nel salvataggio del brano", e);
            throw new InternalServerErrorException("Errore nel salvataggio del brano!");
        }
    }

    // Restituisce il file audio di un brano, solo se appartiene all'utente
    @Transactional
    public Path getAudioFile(Long id, String username) {
        User user = findUser(username);
        Track track = trackRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new NotFoundException("Brano non trovato!"));

        Path file = Paths.get(storagePath).resolve(track.getAudioPath());
        if (!Files.isRegularFile(file)) {
            throw new NotFoundException("File audio non trovato!");
        }
        return file;
    }

    @Transactional
    public void deleteTrack(Long id, String username) {
        User user = findUser(username);
        Track track = trackRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new NotFoundException("Brano non trovato!"));

        Path file = Paths.get(storagePath).resolve(track.getAudioPath());
        trackRepository.delete(track);
        deleteFileQuietly(file);
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Utente non trovato!"));
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private void deleteFileQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            LOG.warn("Impossibile cancellare il file " + file + ": " + e.getMessage());
        }
    }
}
