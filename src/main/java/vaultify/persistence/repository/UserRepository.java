package vaultify.persistence.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import vaultify.persistence.entity.User;

import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class UserRepository implements PanacheRepositoryBase<User, Long> {

    public Optional<User> findByUsername(String username) {
        String query = "SELECT u FROM User u WHERE u.username = :username";
        return find(query, Map.of("username", username)).firstResultOptional();
    }

    public boolean usernameExists(String username) {
        return findByUsername(username).isPresent();
    }

    public boolean emailExists(String email) {
        String query = "SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)";
        return find(query, Map.of("email", email)).firstResultOptional().isPresent();
    }
}