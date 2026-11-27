package vaultify.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import vaultify.persistence.entity.User;
import vaultify.persistence.repository.UserRepository;
import vaultify.service.model.UserDTO;

import java.time.Duration;
import java.util.Optional;

@ApplicationScoped
public class UserService {

    private final UserRepository userRepository;

    @ConfigProperty(name = "vaultify.jwt.duration-minutes", defaultValue = "60")
    long jwtDurationMinutes;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public Optional<String> register(UserDTO.RegisterDTO dto) {
        if (dto == null || dto.getUsername() == null || dto.getUsername().isBlank()) {
            return Optional.of("L'username non può essere vuoto!");
        }
        if (dto.getEmail() == null || dto.getEmail().isBlank()) {
            return Optional.of("L'email non può essere vuota!");
        }
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            return Optional.of("La password non può essere vuota!");
        }

        String username = dto.getUsername().strip();
        String email = dto.getEmail().strip();

        if (username.length() > 50) {
            return Optional.of("L'username non può superare i 50 caratteri!");
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return Optional.of("L'email non è valida!");
        }
        if (dto.getPassword().length() < 8) {
            return Optional.of("La password deve avere almeno 8 caratteri!");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            return Optional.of("Le password non coincidono!");
        }
        if (userRepository.usernameExists(username)) {
            return Optional.of("Username già in uso!");
        }
        if (userRepository.emailExists(email)) {
            return Optional.of("Email già in uso!");
        }

        String hashed = BcryptUtil.bcryptHash(dto.getPassword());

        User user = new User(username, email, hashed);
        userRepository.persist(user);
        return Optional.empty();
    }

    @Transactional
    public Optional<UserDTO.TokenDTO> login(UserDTO.LoginDTO dto) {
        if (dto == null || dto.getUsername() == null || dto.getPassword() == null) {
            return Optional.empty();
        }

        Optional<User> userOpt = userRepository.findByUsername(dto.getUsername().strip());
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }

        User user = userOpt.get();
        if (!BcryptUtil.matches(dto.getPassword(), user.getPasswordHash())) {
            return Optional.empty();
        }

        long expiresInSeconds = Duration.ofMinutes(jwtDurationMinutes).toSeconds();

        String token = Jwt.issuer("vaultify")
                .upn(user.getUsername())
                .subject(String.valueOf(user.getId()))
                .groups("user")
                .expiresIn(Duration.ofSeconds(expiresInSeconds))
                .sign();

        return Optional.of(new UserDTO.TokenDTO(token, expiresInSeconds, user.getUsername()));
    }

    @Transactional
    public UserDTO getByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(UserDTO::from)
                .orElseThrow(() -> new NotFoundException("Utente non trovato!"));
    }
}