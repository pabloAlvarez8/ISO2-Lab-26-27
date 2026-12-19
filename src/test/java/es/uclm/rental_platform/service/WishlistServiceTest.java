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
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 10L)).thenReturn(true);

        boolean added = wishlistService.toggleWishlist(1L, 10L);

        assertFalse(added);
        verify(wishlistRepository).deleteByUserIdAndPropertyId(1L, 10L);
        verify(wishlistRepository, never()).save(any());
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
    void isInWishlist_AndCountUserWishlist_HandleNullAndValidIds() {
        assertFalse(wishlistService.isInWishlist(null, 10L));
        assertFalse(wishlistService.isInWishlist(1L, null));
        assertEquals(0L, wishlistService.countUserWishlist(null));

        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 10L)).thenReturn(true);
        when(wishlistRepository.countByUserId(1L)).thenReturn(3L);

        assertTrue(wishlistService.isInWishlist(1L, 10L));
        assertEquals(3L, wishlistService.countUserWishlist(1L));
    }
}
