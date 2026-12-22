package es.uclm.rental_platform.service;

import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.persistence.UserRepository;
import es.uclm.rental_platform.service.exception.InvalidCredentialsException;
import es.uclm.rental_platform.service.exception.InvalidRegistrationDataException;
import es.uclm.rental_platform.service.exception.UserAlreadyExistsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final String ROLE_TENANT = "TENANT";
    private static final String ROLE_LANDLORD = "LANDLORD";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User registerUser(String name, String email, String rawPassword, String role) {
        String normalizedName = validateName(name);
        String normalizedEmail = validateAndNormalizeEmail(email);
        validatePassword(rawPassword);

        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new UserAlreadyExistsException("El correo electrónico ya está registrado.");
        }

        String assignedRole = resolveRole(role);
        String hashedPassword = passwordEncoder.encode(rawPassword);

        User newUser = new User();
        newUser.setName(normalizedName);
        newUser.setEmail(normalizedEmail);
        newUser.setPasswordHash(hashedPassword);
        newUser.setRole(assignedRole);

        return userRepository.save(newUser);
    }

    private String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
        return name.trim();
    }

    private String validateAndNormalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("El correo electrónico no puede estar vacío.");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new InvalidRegistrationDataException("El formato del correo electrónico no es válido.");
        }
        return normalizedEmail;
    }

    private void validatePassword(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException("La contraseña no puede estar vacía.");
        }
        if (rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new InvalidRegistrationDataException("La contraseña debe tener al menos 8 caracteres.");
        }
    }

    private String resolveRole(String role) {
        if (role == null || role.isBlank()) {
            return ROLE_TENANT;
        }
        String normalizedRole = role.trim().toUpperCase();
        if (!ROLE_TENANT.equals(normalizedRole) && !ROLE_LANDLORD.equals(normalizedRole)) {
            throw new InvalidRegistrationDataException("Rol de usuario no válido. Solo se permiten TENANT o LANDLORD.");
        }
        return normalizedRole;
    }

    public User authenticate(String email, String rawPassword) {
        if (email == null || rawPassword == null) {
            throw new InvalidCredentialsException("Correo o contraseña incorrectos.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
                return user;
            }
        }
        throw new InvalidCredentialsException("Correo o contraseña incorrectos.");
    }

    public Optional<User> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmail(email.trim().toLowerCase());
    }
}
