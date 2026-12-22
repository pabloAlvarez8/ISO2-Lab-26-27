package es.uclm.rental_platform.service;

import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.domain.WishlistItem;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.persistence.UserRepository;
import es.uclm.rental_platform.repository.PropertyRepository;
import es.uclm.rental_platform.repository.WishlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WishlistServiceTest {

    @Mock
    private WishlistRepository wishlistRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @InjectMocks
    private WishlistService wishlistService;

    private User user;
    private Property property;

    @BeforeEach
    void setUp() {
        user = new User("Mario López", "mario@example.com", "hashedPass", "TENANT");
        user.setId(1L);

        property = new Property("Loft Prado", 115.0, "Loft", "Madrid", 2, true);
        property.setId(10L);
    }

    @Test
    void addToWishlist_WhenValid_SavesItem() {
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 10L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(property));
        when(wishlistRepository.save(any(WishlistItem.class))).thenAnswer(inv -> inv.getArgument(0));

        WishlistItem saved = wishlistService.addToWishlist(1L, 10L);

        assertNotNull(saved);
        assertEquals(user.getId(), saved.getUser().getId());
        assertEquals(property.getId(), saved.getProperty().getId());
        verify(wishlistRepository).save(any(WishlistItem.class));
    }

    @Test
    void addToWishlist_WhenAlreadyExists_ThrowsIllegalStateException() {
        // Arrange (TC-W05: duplicado en wishlist)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 10L)).thenReturn(true);

        // Act & Assert
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> wishlistService.addToWishlist(1L, 10L)
        );
        assertEquals("Este alojamiento ya está en tu lista de deseos.", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
        verifyNoInteractions(userRepository, propertyRepository);
    }

    @Test
    void addToWishlist_WhenUserIdIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-W02: D1 — userId == null)

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.addToWishlist(null, 10L)
        );
        assertEquals("El identificador de usuario es obligatorio.", exception.getMessage());
        verifyNoInteractions(wishlistRepository, userRepository, propertyRepository);
    }

    @Test
    void addToWishlist_WhenPropertyIdIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-W03: D2 — propertyId == null)

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.addToWishlist(1L, null)
        );
        assertEquals("El identificador del alojamiento es obligatorio.", exception.getMessage());
        verifyNoInteractions(wishlistRepository, userRepository, propertyRepository);
    }

    @Test
    void addToWishlist_WhenBothIdsAreNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-W04: ambos IDs nulos, falla primero D1)

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.addToWishlist(null, null)
        );
        assertEquals("El identificador de usuario es obligatorio.", exception.getMessage());
        verifyNoInteractions(wishlistRepository, userRepository, propertyRepository);
    }

    @Test
    void addToWishlist_WhenUserNotFound_ThrowsIllegalArgumentException() {
        when(wishlistRepository.existsByUserIdAndPropertyId(99L, 10L)).thenReturn(false);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> wishlistService.addToWishlist(99L, 10L));
        verify(wishlistRepository, never()).save(any());
    }

    @Test
    void addToWishlist_WhenUserIdIsZero_ThrowsIllegalArgumentException() {
        // Arrange (TC-W07: VL ligera userId == 0L)
        when(wishlistRepository.existsByUserIdAndPropertyId(0L, 10L)).thenReturn(false);
        when(userRepository.findById(0L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.addToWishlist(0L, 10L)
        );
        assertEquals("Usuario no encontrado con id: 0", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void addToWishlist_WhenUserIdIsNegativeOne_ThrowsIllegalArgumentException() {
        // Arrange (TC-W08: VL ligera userId == -1L)
        when(wishlistRepository.existsByUserIdAndPropertyId(-1L, 10L)).thenReturn(false);
        when(userRepository.findById(-1L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.addToWishlist(-1L, 10L)
        );
        assertEquals("Usuario no encontrado con id: -1", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void addToWishlist_WhenPropertyNotFound_ThrowsIllegalArgumentException() {
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 99L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(propertyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> wishlistService.addToWishlist(1L, 99L));
        verify(wishlistRepository, never()).save(any());
    }

    @Test
    void addToWishlist_WhenPropertyIdIsZero_ThrowsIllegalArgumentException() {
        // Arrange (TC-W10: VL ligera propertyId == 0L)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 0L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(propertyRepository.findById(0L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.addToWishlist(1L, 0L)
        );
        assertEquals("Alojamiento no encontrado con id: 0", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
    }

    @Test
    void addToWishlist_WhenPropertyIdIsNegativeOne_ThrowsIllegalArgumentException() {
        // Arrange (TC-W11: VL ligera propertyId == -1L)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, -1L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(propertyRepository.findById(-1L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.addToWishlist(1L, -1L)
        );
        assertEquals("Alojamiento no encontrado con id: -1", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
    }

    @Test
    void removeFromWishlist_WhenValid_DeletesItem() {
        wishlistService.removeFromWishlist(1L, 10L);

        verify(wishlistRepository).deleteByUserIdAndPropertyId(1L, 10L);
    }

    @Test
    void toggleWishlist_WhenNotPresent_AddsAndReturnsTrue() {
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 10L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(property));
        when(wishlistRepository.save(any(WishlistItem.class))).thenAnswer(inv -> inv.getArgument(0));

        boolean added = wishlistService.toggleWishlist(1L, 10L);

        assertTrue(added);
        verify(wishlistRepository).save(any(WishlistItem.class));
        verify(wishlistRepository, never()).deleteByUserIdAndPropertyId(any(), any());
    }

    @Test
    void toggleWishlist_WhenAlreadyPresent_RemovesAndReturnsFalse() {
        // Arrange (TC-T02: baja limpia en wishlist)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 10L)).thenReturn(true);

        // Act
        boolean added = wishlistService.toggleWishlist(1L, 10L);

        // Assert
        assertFalse(added);
        verify(wishlistRepository).deleteByUserIdAndPropertyId(1L, 10L);
        verify(wishlistRepository, never()).save(any());
        verifyNoInteractions(userRepository, propertyRepository);
    }

    @Test
    void toggleWishlist_WhenUserIdIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-T03: D1 — userId == null, validateIds falla antes de consultar repos)

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.toggleWishlist(null, 10L)
        );
        assertEquals("El identificador de usuario es obligatorio.", exception.getMessage());
        verifyNoInteractions(wishlistRepository, userRepository, propertyRepository);
    }

    @Test
    void toggleWishlist_WhenPropertyIdIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-T04: D2 — propertyId == null, validateIds falla antes de consultar repos)

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.toggleWishlist(1L, null)
        );
        assertEquals("El identificador del alojamiento es obligatorio.", exception.getMessage());
        verifyNoInteractions(wishlistRepository, userRepository, propertyRepository);
    }

    @Test
    void toggleWishlist_WhenBothIdsAreNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-T05: ambos IDs nulos, falla primero D1 sin consultar repos)

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.toggleWishlist(null, null)
        );
        assertEquals("El identificador de usuario es obligatorio.", exception.getMessage());
        verifyNoInteractions(wishlistRepository, userRepository, propertyRepository);
    }

    @Test
    void toggleWishlist_WhenUserNotFound_ThrowsIllegalArgumentException() {
        // Arrange (TC-T06: D4 — usuario inexistente en alta)
        when(wishlistRepository.existsByUserIdAndPropertyId(99L, 10L)).thenReturn(false);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.toggleWishlist(99L, 10L)
        );
        assertEquals("Usuario no encontrado con id: 99", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
        verify(wishlistRepository, never()).deleteByUserIdAndPropertyId(any(), any());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void toggleWishlist_WhenUserIdIsZero_ThrowsIllegalArgumentException() {
        // Arrange (TC-T07: VL ligera userId == 0L en alta)
        when(wishlistRepository.existsByUserIdAndPropertyId(0L, 10L)).thenReturn(false);
        when(userRepository.findById(0L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.toggleWishlist(0L, 10L)
        );
        assertEquals("Usuario no encontrado con id: 0", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
        verify(wishlistRepository, never()).deleteByUserIdAndPropertyId(any(), any());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void toggleWishlist_WhenUserIdIsNegativeOne_ThrowsIllegalArgumentException() {
        // Arrange (TC-T08: VL ligera userId == -1L en alta)
        when(wishlistRepository.existsByUserIdAndPropertyId(-1L, 10L)).thenReturn(false);
        when(userRepository.findById(-1L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.toggleWishlist(-1L, 10L)
        );
        assertEquals("Usuario no encontrado con id: -1", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
        verify(wishlistRepository, never()).deleteByUserIdAndPropertyId(any(), any());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void toggleWishlist_WhenPropertyNotFound_ThrowsIllegalArgumentException() {
        // Arrange (TC-T09: D5 — propiedad inexistente en alta)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 99L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(propertyRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.toggleWishlist(1L, 99L)
        );
        assertEquals("Alojamiento no encontrado con id: 99", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
        verify(wishlistRepository, never()).deleteByUserIdAndPropertyId(any(), any());
    }

    @Test
    void toggleWishlist_WhenPropertyIdIsZero_ThrowsIllegalArgumentException() {
        // Arrange (TC-T10: VL ligera propertyId == 0L en alta)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 0L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(propertyRepository.findById(0L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.toggleWishlist(1L, 0L)
        );
        assertEquals("Alojamiento no encontrado con id: 0", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
        verify(wishlistRepository, never()).deleteByUserIdAndPropertyId(any(), any());
    }

    @Test
    void toggleWishlist_WhenPropertyIdIsNegativeOne_ThrowsIllegalArgumentException() {
        // Arrange (TC-T11: VL ligera propertyId == -1L en alta)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, -1L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(propertyRepository.findById(-1L)).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> wishlistService.toggleWishlist(1L, -1L)
        );
        assertEquals("Alojamiento no encontrado con id: -1", exception.getMessage());
        verify(wishlistRepository, never()).save(any());
        verify(wishlistRepository, never()).deleteByUserIdAndPropertyId(any(), any());
    }

    @Test
    void getUserWishlist_WhenValid_ReturnsList() {
        WishlistItem item = new WishlistItem(user, property);
        when(wishlistRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(item));

        List<WishlistItem> result = wishlistService.getUserWishlist(1L);

        assertEquals(1, result.size());
        verify(wishlistRepository).findByUserIdOrderByCreatedAtDesc(1L);
    }

    @Test
    void getUserWishlist_WhenUserIdNull_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> wishlistService.getUserWishlist(null));
        verifyNoInteractions(wishlistRepository);
    }

    @Test
    void countUserWishlist_WhenNullAndValidId_ReturnsExpectedCount() {
        // Arrange
        when(wishlistRepository.countByUserId(1L)).thenReturn(3L);

        // Act
        long nullCount = wishlistService.countUserWishlist(null);
        long validCount = wishlistService.countUserWishlist(1L);

        // Assert
        assertEquals(0L, nullCount);
        assertEquals(3L, validCount);
        verify(wishlistRepository).countByUserId(1L);
        verifyNoInteractions(userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenPresentInWishlist_ReturnsTrue() {
        // Arrange (TC-I01: caso válido limpio — presente en wishlist)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 10L)).thenReturn(true);

        // Act
        boolean result = wishlistService.isInWishlist(1L, 10L);

        // Assert
        assertTrue(result);
        verify(wishlistRepository).existsByUserIdAndPropertyId(1L, 10L);
        verifyNoInteractions(userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenNotPresentInWishlist_ReturnsFalse() {
        // Arrange (TC-I02: caso válido limpio — no presente en wishlist)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 10L)).thenReturn(false);

        // Act
        boolean result = wishlistService.isInWishlist(1L, 10L);

        // Assert
        assertFalse(result);
        verify(wishlistRepository).existsByUserIdAndPropertyId(1L, 10L);
        verifyNoInteractions(userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenUserIdIsNull_ReturnsFalseWithoutRepositoryCalls() {
        // Arrange (TC-I03: D1 C1a=T — cortocircuito con userId == null)

        // Act
        boolean result = wishlistService.isInWishlist(null, 10L);

        // Assert
        assertFalse(result);
        verifyNoInteractions(wishlistRepository, userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenPropertyIdIsNull_ReturnsFalseWithoutRepositoryCalls() {
        // Arrange (TC-I04: D1 C1a=F, C1b=T — propertyId == null)

        // Act
        boolean result = wishlistService.isInWishlist(1L, null);

        // Assert
        assertFalse(result);
        verifyNoInteractions(wishlistRepository, userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenBothIdsAreNull_ReturnsFalseWithoutRepositoryCalls() {
        // Arrange (TC-I05: D1 ambos IDs nulos)

        // Act
        boolean result = wishlistService.isInWishlist(null, null);

        // Assert
        assertFalse(result);
        verifyNoInteractions(wishlistRepository, userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenUserIdIsZero_DelegatesAndReturnsFalse() {
        // Arrange (TC-I06: VL ligera userId == 0L)
        when(wishlistRepository.existsByUserIdAndPropertyId(0L, 10L)).thenReturn(false);

        // Act
        boolean result = wishlistService.isInWishlist(0L, 10L);

        // Assert
        assertFalse(result);
        verify(wishlistRepository).existsByUserIdAndPropertyId(0L, 10L);
        verifyNoInteractions(userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenUserIdIsNegativeOne_DelegatesAndReturnsFalse() {
        // Arrange (TC-I07: VL ligera userId == -1L)
        when(wishlistRepository.existsByUserIdAndPropertyId(-1L, 10L)).thenReturn(false);

        // Act
        boolean result = wishlistService.isInWishlist(-1L, 10L);

        // Assert
        assertFalse(result);
        verify(wishlistRepository).existsByUserIdAndPropertyId(-1L, 10L);
        verifyNoInteractions(userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenPropertyIdIsZero_DelegatesAndReturnsFalse() {
        // Arrange (TC-I08: VL ligera propertyId == 0L)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 0L)).thenReturn(false);

        // Act
        boolean result = wishlistService.isInWishlist(1L, 0L);

        // Assert
        assertFalse(result);
        verify(wishlistRepository).existsByUserIdAndPropertyId(1L, 0L);
        verifyNoInteractions(userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenPropertyIdIsNegativeOne_DelegatesAndReturnsFalse() {
        // Arrange (TC-I09: VL ligera propertyId == -1L)
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, -1L)).thenReturn(false);

        // Act
        boolean result = wishlistService.isInWishlist(1L, -1L);

        // Assert
        assertFalse(result);
        verify(wishlistRepository).existsByUserIdAndPropertyId(1L, -1L);
        verifyNoInteractions(userRepository, propertyRepository);
    }

    @Test
    void isInWishlist_WhenIdsDoNotExist_DelegatesAndReturnsFalse() {
        // Arrange (TC-I10: IDs inexistentes 99L, 99L)
        when(wishlistRepository.existsByUserIdAndPropertyId(99L, 99L)).thenReturn(false);

        // Act
        boolean result = wishlistService.isInWishlist(99L, 99L);

        // Assert
        assertFalse(result);
        verify(wishlistRepository).existsByUserIdAndPropertyId(99L, 99L);
        verifyNoInteractions(userRepository, propertyRepository);
    }
}
