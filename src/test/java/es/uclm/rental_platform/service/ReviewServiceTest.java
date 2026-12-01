package es.uclm.rental_platform.service;

import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.domain.Review;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.persistence.UserRepository;
import es.uclm.rental_platform.repository.PropertyRepository;
import es.uclm.rental_platform.repository.ReviewRepository;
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
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReviewService reviewService;

    private Property property;
    private User author;

    @BeforeEach
    void setUp() {
        property = new Property("Loft Retiro", 100.0, "Loft", "Madrid", 2, true);
        property.setId(1L);

        author = new User("Lucía Gómez", "lucia@example.com", "hashedPass", "TENANT");
        author.setId(10L);
    }

    @Test
    void addReview_WhenPropertyIdNull_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(null, 10L, "Lucía", 4.5, "Buen sitio"));
        verifyNoInteractions(propertyRepository, reviewRepository);
    }

    @Test
    void addReview_WhenPropertyNotFound_ThrowsIllegalArgumentException() {
        when(propertyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(99L, 10L, "Lucía", 4.5, "Buen sitio"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenRatingBelowMinimum_ThrowsIllegalArgumentException() {
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 0.0, "Muy malo"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenRatingAboveMaximum_ThrowsIllegalArgumentException() {
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 5.5, "Excelente"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenRatingNotHalfStep_ThrowsIllegalArgumentException() {
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 3.3, "Normal"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenCommentBlank_ThrowsIllegalArgumentException() {
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 4.0, "   "));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenCommentExceeds1000Chars_ThrowsIllegalArgumentException() {
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        String tooLong = "a".repeat(1001);

        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 4.0, tooLong));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenValidWithRegisteredUser_SavesAndRecalculatesPropertyMetrics() {
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(userRepository.findById(10L)).thenReturn(Optional.of(author));

        Review existing = new Review(property, author, "Lucía Gómez", 4.0, "Muy bien");
        Review saved = new Review(property, author, "Lucía Gómez", 4.5, "Fantástico apartamento");
        when(reviewRepository.save(any(Review.class))).thenReturn(saved);
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(saved, existing));

        Review result = reviewService.addReview(1L, 10L, null, 4.5, "Fantástico apartamento");

        assertNotNull(result);
        assertEquals(4.3, property.getRating());
        assertEquals(2, property.getReviewCount());
        verify(propertyRepository).save(property);
    }

    @Test
    void addReview_WhenAnonymousWithoutAuthorName_UsesDefaultAuthorName() {
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        Review result = reviewService.addReview(1L, null, "  ", 5.0, "Todo perfecto");

        assertEquals("Huésped verificado", result.getAuthorName());
        assertNull(result.getAuthor());
    }

    @Test
    void getReviewsByProperty_DelegatesToRepository() {
        Review r = new Review(property, author, "Lucía", 5.0, "Genial");
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(r));

        List<Review> reviews = reviewService.getReviewsByProperty(1L);

        assertEquals(1, reviews.size());
        verify(reviewRepository).findByPropertyIdOrderByCreatedAtDesc(1L);
    }

    @Test
    void countReviewsByProperty_DelegatesToRepository() {
        when(reviewRepository.countByPropertyId(1L)).thenReturn(4L);

        assertEquals(4L, reviewService.countReviewsByProperty(1L));
        verify(reviewRepository).countByPropertyId(1L);
    }
}
