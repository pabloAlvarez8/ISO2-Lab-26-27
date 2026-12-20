package es.uclm.rental_platform.repository;

import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.domain.Review;
import es.uclm.rental_platform.persistence.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class ReviewRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Property property;
    private User author;

    @BeforeEach
    void setUp() {
        author = new User("Carlos Ruiz", "carlos@example.com", "hashedPassword", "TENANT");
        entityManager.persistAndFlush(author);

        property = new Property("Calle Sol 12", 95.0, "Apartamento", "Madrid", 3, true);
        entityManager.persistAndFlush(property);
    }

    @Test
    void findByPropertyIdOrderByCreatedAtDesc_ReturnsReviewsNewestFirst() {
        Review older = new Review(property, author, "Carlos", 4.0, "Muy buena estancia.");
        older.setCreatedAt(LocalDateTime.now().minusDays(2));
        entityManager.persistAndFlush(older);

        Review newer = new Review(property, author, "Carlos", 5.0, "Repetiría sin duda.");
        newer.setCreatedAt(LocalDateTime.now().minusHours(1));
        entityManager.persistAndFlush(newer);

        List<Review> reviews = reviewRepository.findByPropertyIdOrderByCreatedAtDesc(property.getId());

        assertEquals(2, reviews.size());
        assertEquals(newer.getId(), reviews.get(0).getId());
        assertEquals(older.getId(), reviews.get(1).getId());
    }

    @Test
    void countByPropertyId_WhenPropertyHasReviews_ReturnsExactCount() {
        entityManager.persistAndFlush(new Review(property, author, "Carlos", 4.5, "Genial ubicación."));
        entityManager.persistAndFlush(new Review(property, null, "Invitado", 3.5, "Correcto."));

        assertEquals(2L, reviewRepository.countByPropertyId(property.getId()));
    }

    @Test
    void countByPropertyId_WhenPropertyHasNoReviews_ReturnsZero() {
        assertEquals(0L, reviewRepository.countByPropertyId(property.getId()));
    }
}
