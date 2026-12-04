package vaultify.persistence.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import vaultify.persistence.entity.Playlist;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class PlaylistRepository implements PanacheRepositoryBase<Playlist, Long> {

    // Le playlist di un utente, dalla piu' recente
    public List<Playlist> findByUserId(Long userId) {
        String query = "SELECT p FROM Playlist p WHERE p.user.id = :userId ORDER BY p.createdAt DESC";
        return find(query, Map.of("userId", userId)).list();
    }

    // Cerca per id E per proprietario: un utente non puo' toccare le playlist degli altri
    public Optional<Playlist> findByIdAndUserId(Long id, Long userId) {
        String query = "SELECT p FROM Playlist p WHERE p.id = :id AND p.user.id = :userId";
        return find(query, Map.of("id", id, "userId", userId)).firstResultOptional();
    }
}