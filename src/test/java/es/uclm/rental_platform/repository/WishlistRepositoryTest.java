package es.uclm.rental_platform.repository;

import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.domain.WishlistItem;
import es.uclm.rental_platform.persistence.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class WishlistRepositoryTest {

    @Autowired
    private WishlistRepository wishlistRepository;

    @Autowired
    private TestEntityManager entityManager;

    private User user;
    private Property firstProperty;
    private Property secondProperty;

    @BeforeEach
    void setUp() {
        user = new User("Elena Torres", "elena@example.com", "hashedPass", "TENANT");
        entityManager.persistAndFlush(user);

        firstProperty = new Property("Ático Sol", 130.0, "Apartamento", "Madrid", 4, true);
        entityManager.persistAndFlush(firstProperty);

        secondProperty = new Property("Casa Sierra", 175.0, "Casa", "Segovia", 6, true);
        entityManager.persistAndFlush(secondProperty);
    }

    @Test
    void findByUserIdOrderByCreatedAtDesc_ReturnsNewestFirstAndLoadsProperty() {
        WishlistItem older = new WishlistItem(user, firstProperty);
        older.setCreatedAt(LocalDateTime.now().minusDays(2));
        entityManager.persistAndFlush(older);

        WishlistItem newer = new WishlistItem(user, secondProperty);
        newer.setCreatedAt(LocalDateTime.now().minusMinutes(10));
        entityManager.persistAndFlush(newer);

        List<WishlistItem> items = wishlistRepository.findByUserIdOrderByCreatedAtDesc(user.getId());

        assertEquals(2, items.size());
        assertEquals(secondProperty.getId(), items.get(0).getProperty().getId());
        assertEquals(firstProperty.getId(), items.get(1).getProperty().getId());
    }

    @Test
    void existsByUserIdAndPropertyId_WhenPresentAndAbsent_ReturnsExpected() {
        entityManager.persistAndFlush(new WishlistItem(user, firstProperty));

        assertTrue(wishlistRepository.existsByUserIdAndPropertyId(user.getId(), firstProperty.getId()));
        assertFalse(wishlistRepository.existsByUserIdAndPropertyId(user.getId(), secondProperty.getId()));
    }

    @Test
    void countByUserId_ReturnsExactCount() {
        entityManager.persistAndFlush(new WishlistItem(user, firstProperty));
        entityManager.persistAndFlush(new WishlistItem(user, secondProperty));

        assertEquals(2L, wishlistRepository.countByUserId(user.getId()));
    }

    @Test
    void deleteByUserIdAndPropertyId_RemovesItem() {
        entityManager.persistAndFlush(new WishlistItem(user, firstProperty));

        wishlistRepository.deleteByUserIdAndPropertyId(user.getId(), firstProperty.getId());
        entityManager.flush();

        assertFalse(wishlistRepository.existsByUserIdAndPropertyId(user.getId(), firstProperty.getId()));
        assertEquals(0L, wishlistRepository.countByUserId(user.getId()));
    }

    @Test
    void save_WhenDuplicateUserAndProperty_ThrowsDataIntegrityViolationException() {
        entityManager.persistAndFlush(new WishlistItem(user, firstProperty));

        assertThrows(DataIntegrityViolationException.class, () -> {
            wishlistRepository.saveAndFlush(new WishlistItem(user, firstProperty));
        });
    }
}
