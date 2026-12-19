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
        when(wishlistRepository.existsByUserIdAndPropertyId(1L, 10L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> wishlistService.addToWishlist(1L, 10L));
        verify(wishlistRepository, never()).save(any());
    }

    @Test
    void addToWishlist_WhenIdsNull_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> wishlistService.addToWishlist(null, 10L));
        assertThrows(IllegalArgumentException.class, () -> wishlistService.addToWishlist(1L, null));
        verifyNoInteractions(wishlistRepository);
    }

    @Test
    void addToWishlist_WhenUserNotFound_ThrowsIllegalArgumentException() {
        when(wishlistRepository.existsByUserIdAndPropertyId(99L, 10L)).thenReturn(false);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> wishlistService.addToWishlist(99L, 10L));
        verify(wishlistRepository, never()).save(any());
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
