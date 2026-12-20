package es.uclm.rental_platform.service;

import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.domain.WishlistItem;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.persistence.UserRepository;
import es.uclm.rental_platform.repository.PropertyRepository;
import es.uclm.rental_platform.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;

    public WishlistService(WishlistRepository wishlistRepository,
                           UserRepository userRepository,
                           PropertyRepository propertyRepository) {
        this.wishlistRepository = wishlistRepository;
        this.userRepository = userRepository;
        this.propertyRepository = propertyRepository;
    }

    @Transactional
    public WishlistItem addToWishlist(Long userId, Long propertyId) {
        validateIds(userId, propertyId);

        if (wishlistRepository.existsByUserIdAndPropertyId(userId, propertyId)) {
            throw new IllegalStateException("Este alojamiento ya está en tu lista de deseos.");
        }

        return saveNewItem(userId, propertyId);
    }

    @Transactional
    public void removeFromWishlist(Long userId, Long propertyId) {
        validateIds(userId, propertyId);
        wishlistRepository.deleteByUserIdAndPropertyId(userId, propertyId);
    }

    @Transactional
    public boolean toggleWishlist(Long userId, Long propertyId) {
        validateIds(userId, propertyId);

        if (wishlistRepository.existsByUserIdAndPropertyId(userId, propertyId)) {
            wishlistRepository.deleteByUserIdAndPropertyId(userId, propertyId);
            return false;
        }

        saveNewItem(userId, propertyId);
        return true;
    }

    public List<WishlistItem> getUserWishlist(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("El identificador de usuario es obligatorio.");
        }
        return wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public boolean isInWishlist(Long userId, Long propertyId) {
        if (userId == null || propertyId == null) {
            return false;
        }
        return wishlistRepository.existsByUserIdAndPropertyId(userId, propertyId);
    }

    public long countUserWishlist(Long userId) {
        if (userId == null) {
            return 0L;
        }
        return wishlistRepository.countByUserId(userId);
    }

    private WishlistItem saveNewItem(Long userId, Long propertyId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con id: " + userId));
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new IllegalArgumentException("Alojamiento no encontrado con id: " + propertyId));
        return wishlistRepository.save(new WishlistItem(user, property));
    }

    private void validateIds(Long userId, Long propertyId) {
        if (userId == null) {
            throw new IllegalArgumentException("El identificador de usuario es obligatorio.");
        }
        if (propertyId == null) {
            throw new IllegalArgumentException("El identificador del alojamiento es obligatorio.");
        }
    }
}
