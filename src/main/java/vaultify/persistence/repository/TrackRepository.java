package vaultify.persistence.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import vaultify.persistence.entity.Track;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class TrackRepository implements PanacheRepositoryBase<Track, Long> {

    // I brani di un utente, dal piu' recente
    public List<Track> findByUserId(Long userId) {
        String query = "SELECT t FROM Track t WHERE t.user.id = :userId ORDER BY t.createdAt DESC";
        return find(query, Map.of("userId", userId)).list();
    }

    // Cerca per id E per proprietario: un utente non puo' toccare i brani degli altri
    public Optional<Track> findByIdAndUserId(Long id, Long userId) {
        String query = "SELECT t FROM Track t WHERE t.id = :id AND t.user.id = :userId";
        return find(query, Map.of("id", id, "userId", userId)).firstResultOptional();
    }
}
