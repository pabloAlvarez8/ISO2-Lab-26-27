package es.uclm.rental_platform.service;

import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.domain.Review;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.persistence.UserRepository;
import es.uclm.rental_platform.repository.PropertyRepository;
import es.uclm.rental_platform.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private static final double MIN_RATING = 0.5;
    private static final double MAX_RATING = 5.0;
    private static final double HALF_STAR_MULTIPLIER = 2.0;
    private static final double RATING_STEP_TOLERANCE = 0.001;
    private static final int MAX_COMMENT_LENGTH = 1000;
    private static final double DEFAULT_AVERAGE_RATING = 5.0;
    private static final double RATING_ROUNDING_SCALE = 10.0;
    private static final String DEFAULT_AUTHOR_NAME = "Huésped verificado";

    private final ReviewRepository reviewRepository;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;

    public ReviewService(ReviewRepository reviewRepository,
                         PropertyRepository propertyRepository,
                         UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.propertyRepository = propertyRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Review addReview(Long propertyId, Long userId, String authorName, double rating, String comment) {
        if (propertyId == null) {
            throw new IllegalArgumentException("El identificador del alojamiento es obligatorio.");
        }

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new IllegalArgumentException("Alojamiento no encontrado con id: " + propertyId));

        validateRating(rating);
        validateComment(comment);

        User author = userId != null ? userRepository.findById(userId).orElse(null) : null;
        String effectiveAuthorName = resolveAuthorName(author, authorName);

        Review review = new Review(property, author, effectiveAuthorName, rating, comment);
        Review savedReview = reviewRepository.save(review);

        recalculatePropertyRating(property, propertyId);

        return savedReview;
    }

    private void validateRating(double rating) {
        if (rating < MIN_RATING || rating > MAX_RATING) {
            throw new IllegalArgumentException("La puntuación debe estar comprendida entre 0.5 y 5.0 estrellas.");
        }
        double doubled = rating * HALF_STAR_MULTIPLIER;
        if (Math.abs(doubled - Math.round(doubled)) > RATING_STEP_TOLERANCE) {
            throw new IllegalArgumentException("La puntuación debe incrementarse en intervalos de 0.5 estrellas.");
        }
    }

    private void validateComment(String comment) {
        if (comment == null || comment.trim().isBlank()) {
            throw new IllegalArgumentException("Debes incluir un comentario con tu valoración.");
        }
        if (comment.trim().length() > MAX_COMMENT_LENGTH) {
            throw new IllegalArgumentException("El comentario no puede superar los 1000 caracteres.");
        }
    }

    private String resolveAuthorName(User author, String authorName) {
        String effectiveAuthorName = authorName;
        if (author != null && (effectiveAuthorName == null || effectiveAuthorName.isBlank())) {
            effectiveAuthorName = author.getName();
        }
        if (effectiveAuthorName == null || effectiveAuthorName.isBlank()) {
            return DEFAULT_AUTHOR_NAME;
        }
        return effectiveAuthorName;
    }

    private void recalculatePropertyRating(Property property, Long propertyId) {
        List<Review> allReviews = reviewRepository.findByPropertyIdOrderByCreatedAtDesc(propertyId);
        double totalSum = 0.0;
        for (Review r : allReviews) {
            totalSum += r.getRating();
        }
        double average = allReviews.isEmpty() ? DEFAULT_AVERAGE_RATING : (totalSum / allReviews.size());
        double roundedAverage = Math.round(average * RATING_ROUNDING_SCALE) / RATING_ROUNDING_SCALE;

        property.setRating(roundedAverage);
        property.setReviewCount(allReviews.size());
        propertyRepository.save(property);
    }

    public List<Review> getReviewsByProperty(Long propertyId) {
        return reviewRepository.findByPropertyIdOrderByCreatedAtDesc(propertyId);
    }

    public long countReviewsByProperty(Long propertyId) {
        return reviewRepository.countByPropertyId(propertyId);
    }
}
