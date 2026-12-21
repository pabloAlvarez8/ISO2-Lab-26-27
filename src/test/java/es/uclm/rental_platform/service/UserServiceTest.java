package es.uclm.rental_platform.service;

import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.persistence.UserRepository;
import es.uclm.rental_platform.service.exception.InvalidCredentialsException;
import es.uclm.rental_platform.service.exception.InvalidRegistrationDataException;
import es.uclm.rental_platform.service.exception.UserAlreadyExistsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void registerUser_WithValidData_SavesUserWithHashedPassword() {
        User registered = userService.registerUser("Carlos Ruiz", "carlos@example.com", "SecretPass123", "LANDLORD");

        assertNotNull(registered.getId());
        assertEquals("Carlos Ruiz", registered.getName());
        assertEquals("carlos@example.com", registered.getEmail());
        assertEquals("LANDLORD", registered.getRole());
        
        // Comprobar que no se guarda en texto plano y usa formato BCrypt
        assertNotEquals("SecretPass123", registered.getPasswordHash());
        assertTrue(registered.getPasswordHash().startsWith("$2a$") || registered.getPasswordHash().startsWith("$2b$"));
    }

    @Test
    void registerUser_WithPasswordExactly8Chars_Succeeds() {
        User registered = userService.registerUser("Marta Díaz", "marta@example.com", "12345678", "TENANT");

        assertNotNull(registered.getId());
        assertEquals("marta@example.com", registered.getEmail());
        assertNotEquals("12345678", registered.getPasswordHash());
    }

    @Test
    void registerUser_WithPasswordLessThan8Chars_ThrowsInvalidRegistrationDataException() {
        InvalidRegistrationDataException exception = assertThrows(
                InvalidRegistrationDataException.class,
                () -> userService.registerUser("Pedro Gómez", "pedro@example.com", "1234567", "TENANT")
        );

        assertEquals("La contraseña debe tener al menos 8 caracteres.", exception.getMessage());
        assertTrue(userRepository.findByEmail("pedro@example.com").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"correo-invalido", "sin-arroba.com", "@sinusuario.com", "usuario@sindominio", "usuario@dominio.c", "espacios en@correo.com"})
    void registerUser_WithInvalidEmailFormat_ThrowsInvalidRegistrationDataException(String invalidEmail) {
        InvalidRegistrationDataException exception = assertThrows(
                InvalidRegistrationDataException.class,
                () -> userService.registerUser("Usuario Test", invalidEmail, "PasswordSeguro1", "TENANT")
        );

        assertEquals("El formato del correo electrónico no es válido.", exception.getMessage());
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WithExistingEmail_ThrowsUserAlreadyExistsException() {
        userService.registerUser("Ana Torres", "ana@example.com", "Password123", "TENANT");

        UserAlreadyExistsException exception = assertThrows(
                UserAlreadyExistsException.class,
                () -> userService.registerUser("Ana Duplicada", "ana@example.com", "OtraClaveSegura", "TENANT")
        );

        assertEquals("El correo electrónico ya está registrado.", exception.getMessage());
    }

    @Test
    void registerUser_WithBlankFields_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> userService.registerUser("", "correo@test.com", "PasswordSeguro1", "TENANT"));
        assertThrows(IllegalArgumentException.class, () -> userService.registerUser("Nombre", "", "PasswordSeguro1", "TENANT"));
        assertThrows(IllegalArgumentException.class, () -> userService.registerUser("Nombre", "correo@test.com", "", "TENANT"));
    }

    @Test
    void registerUser_WhenCleanTenantWithNineCharPassword_SavesUserWithHashedPassword() {
        // Arrange (TC-U02b: caso limpio TENANT con contraseña de longitud 9)
        String name = "Lucía Martín";
        String email = "lucia.martin@example.com";
        String rawPassword = "Clave1234";
        String role = "TENANT";

        // Act
        User registered = userService.registerUser(name, email, rawPassword, role);

        // Assert
        assertNotNull(registered.getId());
        assertEquals("Lucía Martín", registered.getName());
        assertEquals("lucia.martin@example.com", registered.getEmail());
        assertEquals("TENANT", registered.getRole());
        assertNotEquals(rawPassword, registered.getPasswordHash());
        assertTrue(registered.getPasswordHash().startsWith("$2a$") || registered.getPasswordHash().startsWith("$2b$"));
    }

    @Test
    void registerUser_WhenRoleNullMinEmailAndNineCharPassword_AssignsDefaultTenant() {
        // Arrange (TC-U03: D7 C7a=T role == null, name len 1, email mínimo TLD 2, password len 9)
        String name = "A";
        String email = "a@b.es";
        String rawPassword = "123456789";

        // Act
        User registered = userService.registerUser(name, email, rawPassword, null);

        // Assert
        assertNotNull(registered.getId());
        assertEquals("A", registered.getName());
        assertEquals("a@b.es", registered.getEmail());
        assertEquals("TENANT", registered.getRole());
        assertNotEquals(rawPassword, registered.getPasswordHash());
    }

    @Test
    void registerUser_WhenRoleBlankAndPaddedUppercaseEmailAndName_NormalizesAndAssignsTenant() {
        // Arrange (TC-U04: D7 C7a=F, C7b=T role blancos, normalización de name y email)
        String name = "  Sofía Pérez  ";
        String email = "  Sofia.Perez+1_a-b@Sub-Mail.COM  ";
        String rawPassword = "Password9";

        // Act
        User registered = userService.registerUser(name, email, rawPassword, "   ");

        // Assert
        assertNotNull(registered.getId());
        assertEquals("Sofía Pérez", registered.getName());
        assertEquals("sofia.perez+1_a-b@sub-mail.com", registered.getEmail());
        assertEquals("TENANT", registered.getRole());
        assertNotEquals(rawPassword, registered.getPasswordHash());
    }

    @Test
    void registerUser_WhenRoleEmptyAndPasswordHasSurroundingSpacesLength8_AssignsTenantAndSaves() {
        // Arrange (TC-U05: D7 C7b=T role "", contraseña de 8 chars con espacios laterales)
        String rawPassword = " 123456 ";

        // Act
        User registered = userService.registerUser("Diego", "diego@example.org", rawPassword, "");

        // Assert
        assertNotNull(registered.getId());
        assertEquals("Diego", registered.getName());
        assertEquals("diego@example.org", registered.getEmail());
        assertEquals("TENANT", registered.getRole());
        assertNotEquals(rawPassword, registered.getPasswordHash());
    }

    @Test
    void registerUser_WhenRoleLandlordLowercaseWithSpaces_NormalizesToLandlord() {
        // Arrange (TC-U06a: normalización de rol LANDLORD en minúsculas con espacios)
        String role = "  landlord  ";

        // Act
        User registered = userService.registerUser("Elena Castro", "elena@example.com", "ClaveSegura9", role);

        // Assert
        assertNotNull(registered.getId());
        assertEquals("LANDLORD", registered.getRole());
    }

    @Test
    void registerUser_WhenRoleTenantLowercaseWithSpaces_NormalizesToTenant() {
        // Arrange (TC-U06b: normalización de rol TENANT en minúsculas con espacios)
        String role = " tenant ";

        // Act
        User registered = userService.registerUser("Raúl Vega", "raul@example.com", "ClaveSegura9", role);

        // Assert
        assertNotNull(registered.getId());
        assertEquals("TENANT", registered.getRole());
    }

    @Test
    void registerUser_WhenNameIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-U07: D1 C1a=T — name == null)

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser(null, "correo@test.com", "PasswordSeguro1", "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenNameIsBlankSpaces_ThrowsIllegalArgumentException() {
        // Arrange (TC-U09: D1 C1a=F, C1b=T — name solo espacios)

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser("   ", "correo@test.com", "PasswordSeguro1", "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenEmailIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-U10: D2 C2a=T — email == null)

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser("Nombre", null, "PasswordSeguro1", "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenEmailIsBlankSpaces_ThrowsIllegalArgumentException() {
        // Arrange (TC-U12: D2 C2a=F, C2b=T — email solo espacios)

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser("Nombre", "   ", "PasswordSeguro1", "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenEmailHasDoubleAt_ThrowsInvalidRegistrationDataException() {
        // Arrange (TC-U14a: regex email inválido con doble @)

        // Act & Assert
        assertThrows(InvalidRegistrationDataException.class,
                () -> userService.registerUser("Usuario Test", "a@@b.com", "PasswordSeguro1", "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenEmailHasForbiddenChar_ThrowsInvalidRegistrationDataException() {
        // Arrange (TC-U14b: regex email inválido con carácter no permitido '$')

        // Act & Assert
        assertThrows(InvalidRegistrationDataException.class,
                () -> userService.registerUser("Usuario Test", "user$1@example.com", "PasswordSeguro1", "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenEmailHasNumericTld_ThrowsInvalidRegistrationDataException() {
        // Arrange (TC-U14c: regex email inválido con TLD numérico)

        // Act & Assert
        assertThrows(InvalidRegistrationDataException.class,
                () -> userService.registerUser("Usuario Test", "user@example.12", "PasswordSeguro1", "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenPasswordIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-U15: D4 C4a=T — rawPassword == null)

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser("Nombre", "correo@test.com", null, "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenPasswordIsEightSpaces_ThrowsIllegalArgumentException() {
        // Arrange (TC-U17: D4 C4a=F, C4b=T — 8 espacios en blanco)

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser("Nombre", "correo@test.com", "        ", "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenPasswordLengthIsOne_ThrowsInvalidRegistrationDataException() {
        // Arrange (TC-U19: D5 — longitud mínima no blanca 1 < 8)

        // Act & Assert
        assertThrows(InvalidRegistrationDataException.class,
                () -> userService.registerUser("Nombre", "correo@test.com", "a", "TENANT"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void registerUser_WhenEmailAlreadyExistsIgnoringCaseAndSpaces_ThrowsUserAlreadyExistsException() {
        // Arrange (TC-U21: duplicado variando mayúsculas y espacios)
        userService.registerUser("Ana Torres", "ana@example.com", "Password123", "TENANT");

        // Act & Assert
        assertThrows(UserAlreadyExistsException.class,
                () -> userService.registerUser("Ana Duplicada", "  ANA@EXAMPLE.COM  ", "OtraClaveSegura", "TENANT"));
        assertEquals(1, userRepository.count());
    }

    @Test
    void registerUser_WhenRoleIsInvalid_ThrowsInvalidRegistrationDataException() {
        // Arrange (TC-U22: D8 C8a=T, C8b=T — rol distinto de TENANT y LANDLORD)

        // Act & Assert
        assertThrows(InvalidRegistrationDataException.class,
                () -> userService.registerUser("Admin Test", "admin@example.com", "PasswordSeguro1", "ADMIN"));
        assertEquals(0, userRepository.count());
    }

    @Test
    void authenticate_WithValidCredentials_ReturnsAuthenticatedUser() {
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        User authenticated = userService.authenticate("laura@example.com", "MiClaveSegura1");

        assertNotNull(authenticated);
        assertEquals("Laura Gómez", authenticated.getName());
    }

    @Test
    void authenticate_WithInvalidPassword_ThrowsInvalidCredentialsException() {
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate("laura@example.com", "ClaveErronea123")
        );

        assertEquals("Correo o contraseña incorrectos.", exception.getMessage());
    }

    @Test
    void authenticate_WithNonExistentEmail_ThrowsInvalidCredentialsException() {
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate("inexistente@example.com", "Cualquiera123")
        );

        assertEquals("Correo o contraseña incorrectos.", exception.getMessage());
    }

    @Test
    void authenticate_WithNullCredentials_ThrowsInvalidCredentialsException() {
        assertThrows(InvalidCredentialsException.class, () -> userService.authenticate(null, "Clave1234"));
        assertThrows(InvalidCredentialsException.class, () -> userService.authenticate("usuario@test.com", null));
    }

    @Test
    void authenticate_WhenEmailHasUppercaseAndSpaces_NormalizesAndReturnsUser() {
        // Arrange (TC-A02: normalización trim().toLowerCase() del email)
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act
        User authenticated = userService.authenticate("  LAURA@EXAMPLE.COM  ", "MiClaveSegura1");

        // Assert
        assertEquals("Laura Gómez", authenticated.getName());
        assertEquals("laura@example.com", authenticated.getEmail());
    }

    @Test
    void authenticate_WhenBothEmailAndPasswordAreNull_ThrowsInvalidCredentialsException() {
        // Arrange (TC-A05: email == null && rawPassword == null)

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate(null, null)
        );
        assertEquals("Correo o contraseña incorrectos.", exception.getMessage());
    }

    @Test
    void authenticate_WhenEmailIsEmpty_ThrowsInvalidCredentialsException() {
        // Arrange (TC-A07: email vacío "")
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate("", "MiClaveSegura1")
        );
        assertEquals("Correo o contraseña incorrectos.", exception.getMessage());
    }

    @Test
    void authenticate_WhenEmailIsBlankSpaces_ThrowsInvalidCredentialsException() {
        // Arrange (TC-A08: email solo espacios)
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate("   ", "MiClaveSegura1")
        );
        assertEquals("Correo o contraseña incorrectos.", exception.getMessage());
    }

    @Test
    void authenticate_WhenPasswordIsEmpty_ThrowsInvalidCredentialsException() {
        // Arrange (TC-A10: contraseña vacía "" con email existente)
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate("laura@example.com", "")
        );
        assertEquals("Correo o contraseña incorrectos.", exception.getMessage());
    }

    @Test
    void authenticate_WhenPasswordHasDifferentCase_ThrowsInvalidCredentialsException() {
        // Arrange (TC-A11a: contraseña sensible a mayúsculas)
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate("laura@example.com", "miclavesegura1")
        );
        assertEquals("Correo o contraseña incorrectos.", exception.getMessage());
    }

    @Test
    void authenticate_WhenPasswordHasSurroundingSpaces_ThrowsInvalidCredentialsException() {
        // Arrange (TC-A11b: contraseña sensible a espacios laterales)
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate("laura@example.com", " MiClaveSegura1 ")
        );
        assertEquals("Correo o contraseña incorrectos.", exception.getMessage());
    }

    @Test
    void findByEmail_WhenCleanRegisteredEmail_ReturnsUser() {
        // Arrange (TC-F01: caso válido limpio con email registrado)
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act
        Optional<User> result = userService.findByEmail("laura@example.com");

        // Assert
        assertTrue(result.isPresent());
        assertEquals("Laura Gómez", result.get().getName());
        assertEquals("laura@example.com", result.get().getEmail());
    }

    @Test
    void findByEmail_WhenEmailHasUppercaseAndSpaces_NormalizesAndReturnsUser() {
        // Arrange (TC-F02: normalización trim().toLowerCase())
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act
        Optional<User> result = userService.findByEmail("  LAURA@EXAMPLE.COM  ");

        // Assert
        assertTrue(result.isPresent());
        assertEquals("Laura Gómez", result.get().getName());
        assertEquals("laura@example.com", result.get().getEmail());
    }

    @Test
    void findByEmail_WhenEmailIsNull_ReturnsEmptyOptional() {
        // Arrange (TC-F03: D1 C1a=T — cortocircuito con email == null)
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act
        Optional<User> result = userService.findByEmail(null);

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void findByEmail_WhenEmailIsEmpty_ReturnsEmptyOptional() {
        // Arrange (TC-F04: D1 C1a=F, C1b=T — cadena vacía "")
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act
        Optional<User> result = userService.findByEmail("");

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void findByEmail_WhenEmailIsBlankSpaces_ReturnsEmptyOptional() {
        // Arrange (TC-F05: D1 C1a=F, C1b=T — solo espacios en blanco)
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act
        Optional<User> result = userService.findByEmail("   ");

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void findByEmail_WhenEmailNotRegistered_ReturnsEmptyOptional() {
        // Arrange (TC-F06: D1=F, usuario no encontrado en BD)
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act
        Optional<User> result = userService.findByEmail("inexistente@example.com");

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void findByEmail_WhenEmailHasInternalSpace_ReturnsEmptyOptional() {
        // Arrange (TC-F07: conjetura espacio interno no recortado por trim())
        userService.registerUser("Laura Gómez", "laura@example.com", "MiClaveSegura1", "TENANT");

        // Act
        Optional<User> result = userService.findByEmail("laura @example.com");

        // Assert
        assertTrue(result.isEmpty());
    }
}
