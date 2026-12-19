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
        assertEquals(5.0, property.getRating());
        assertEquals(0, property.getReviewCount());
        verify(propertyRepository).save(property);
    }

    @Test
    void addReview_WhenMinRatingMinCommentAndAnonymousNullName_UsesDefaultAndRecalculates() {
        // Arrange (TC-RV01: rating == 0.5, comment len 1, userId == null, authorName == null)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
        Review persisted = new Review(property, null, "Huésped verificado", 0.5, "a");
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(persisted));

        // Act
        Review result = reviewService.addReview(1L, null, null, 0.5, "a");

        // Assert
        assertNotNull(result);
        assertNull(result.getAuthor());
        assertEquals("Huésped verificado", result.getAuthorName());
        assertEquals(0.5, result.getRating());
        assertEquals("a", result.getComment());
        assertEquals(0.5, property.getRating());
        assertEquals(1, property.getReviewCount());
        verify(propertyRepository).save(property);
    }

    @Test
    void addReview_WhenRegisteredUserWithBlankAuthorNameAndMinPlusBoundaries_UsesUserName() {
        // Arrange (TC-RV02: rating == 1.0, comment len 2, userId existente, authorName blanco)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(userRepository.findById(10L)).thenReturn(Optional.of(author));
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
        Review persisted = new Review(property, author, "Lucía Gómez", 1.0, "ab");
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(persisted));

        // Act
        Review result = reviewService.addReview(1L, 10L, "   ", 1.0, "ab");

        // Assert
        assertNotNull(result);
        assertEquals(author, result.getAuthor());
        assertEquals("Lucía Gómez", result.getAuthorName());
        assertEquals(1.0, property.getRating());
        assertEquals(1, property.getReviewCount());
        verify(propertyRepository).save(property);
    }

    @Test
    void addReview_WhenRatingJustInsideUpperToleranceAndRegisteredWithExplicitName_KeepsExplicitName() {
        // Arrange (TC-RV03: rating == 3.0004 dentro de tolerancia +0.0004, comment len 999, authorName explícito)
        String comment999 = "a".repeat(999);
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(userRepository.findById(10L)).thenReturn(Optional.of(author));
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
        Review persisted = new Review(property, author, "Alias Propio", 3.0004, comment999);
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(persisted));

        // Act
        Review result = reviewService.addReview(1L, 10L, "Alias Propio", 3.0004, comment999);

        // Assert
        assertNotNull(result);
        assertEquals(author, result.getAuthor());
        assertEquals("Alias Propio", result.getAuthorName());
        assertEquals(999, result.getComment().length());
        assertEquals(3.0, property.getRating());
        assertEquals(1, property.getReviewCount());
        verify(propertyRepository).save(property);
    }

    @Test
    void addReview_WhenRatingJustInsideLowerToleranceComment1000AndUserNotFound_KeepsAuthorName() {
        // Arrange (TC-RV04: rating == 2.9996 dentro de tolerancia -0.0004, comment len 1000, userId no encontrado)
        String comment1000 = "a".repeat(1000);
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
        Review persisted = new Review(property, null, "Carlos", 2.9996, comment1000);
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(persisted));

        // Act
        Review result = reviewService.addReview(1L, 999L, "Carlos", 2.9996, comment1000);

        // Assert
        assertNotNull(result);
        assertNull(result.getAuthor());
        assertEquals("Carlos", result.getAuthorName());
        assertEquals(1000, result.getComment().length());
        assertEquals(3.0, property.getRating());
        assertEquals(1, property.getReviewCount());
        verify(propertyRepository).save(property);
    }

    @Test
    void addReview_WhenComment1000AfterTrimUserNotFoundAndNullName_UsesDefaultAuthorName() {
        // Arrange (TC-RV05: rating == 4.9996 dentro de tolerancia cerca de max, comment 1000 tras trim, userId inexistente)
        String paddedComment1000 = " " + "a".repeat(1000) + " ";
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
        Review persisted = new Review(property, null, "Huésped verificado", 4.9996, paddedComment1000);
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(persisted));

        // Act
        Review result = reviewService.addReview(1L, 999L, null, 4.9996, paddedComment1000);

        // Assert
        assertNotNull(result);
        assertNull(result.getAuthor());
        assertEquals("Huésped verificado", result.getAuthorName());
        assertEquals(1000, result.getComment().length());
        assertEquals(5.0, property.getRating());
        assertEquals(1, property.getReviewCount());
        verify(propertyRepository).save(property);
    }

    @Test
    void addReview_WhenCleanRealisticRegisteredReviewWithPreviousReview_SavesAndRecalculatesAverage() {
        // Arrange (TC-RV06b: caso válido limpio y realista con 1 reseña previa)
        String comment = "Muy buena estancia, todo limpio y bien ubicado.";
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(userRepository.findById(10L)).thenReturn(Optional.of(author));
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
        Review previous = new Review(property, author, "Carlos Ruiz", 5.0, "Excelente ubicación");
        Review current = new Review(property, author, "Lucía Gómez", 4.0, comment);
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(current, previous));

        // Act
        Review result = reviewService.addReview(1L, 10L, "Lucía Gómez", 4.0, comment);

        // Assert
        assertNotNull(result);
        assertEquals(author, result.getAuthor());
        assertEquals("Lucía Gómez", result.getAuthorName());
        assertEquals(4.0, result.getRating());
        assertEquals(comment, result.getComment());
        assertEquals(4.5, property.getRating());
        assertEquals(2, property.getReviewCount());
        verify(propertyRepository).save(property);
    }

    @Test
    void addReview_WhenAnonymousWithExplicitNameMinPlusToleranceAndEmptyReviews_UsesFallbackRatingFive() {
        // Arrange (TC-RV07b: rating == 0.5004 dentro de tolerancia cerca de min, anónimo con nombre, allReviews vacío)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        // Act
        Review result = reviewService.addReview(1L, null, "Visitante", 0.5004, "Ok");

        // Assert
        assertNotNull(result);
        assertNull(result.getAuthor());
        assertEquals("Visitante", result.getAuthorName());
        assertEquals(5.0, property.getRating());
        assertEquals(0, property.getReviewCount());
        verify(propertyRepository).save(property);
    }

    @Test
    void addReview_WhenRatingJustBelowMinimum_ThrowsIllegalArgumentException() {
        // Arrange (TC-RV10: rating == 0.499 justo por debajo de 0.5)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 0.499, "Bien"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenRatingIsNegativeDoubleMaxValue_ThrowsIllegalArgumentException() {
        // Arrange (TC-RV12: extremo inferior -Double.MAX_VALUE)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", -Double.MAX_VALUE, "Bien"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenRatingJustAboveMaximum_ThrowsIllegalArgumentException() {
        // Arrange (TC-RV13: rating == 5.001 justo por encima de 5.0)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 5.001, "Bien"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenRatingIsDoubleMaxValue_ThrowsIllegalArgumentException() {
        // Arrange (TC-RV15: extremo superior Double.MAX_VALUE)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", Double.MAX_VALUE, "Bien"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenRatingJustOutsideUpperHalfStepTolerance_ThrowsIllegalArgumentException() {
        // Arrange (TC-RV16: rating == 3.0006, |doubled - round(doubled)| == 0.0012 > 0.001)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 3.0006, "Bien"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenRatingJustOutsideLowerHalfStepTolerance_ThrowsIllegalArgumentException() {
        // Arrange (TC-RV17: rating == 2.9994, |doubled - round(doubled)| == 0.0012 > 0.001)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 2.9994, "Bien"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenCommentIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-RV19: D5 C5a=T — comment == null)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 4.0, null));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenCommentIsEmpty_ThrowsIllegalArgumentException() {
        // Arrange (TC-RV20: D5 C5a=F, C5b=T — comment == "")
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 4.0, ""));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void addReview_WhenCommentLengthIs1002_ThrowsIllegalArgumentException() {
        // Arrange (TC-RV23: comment de 1002 caracteres, max+2)
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        String comment1002 = "a".repeat(1002);

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(1L, 10L, "Lucía", 4.0, comment1002));
        verify(reviewRepository, never()).save(any());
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
