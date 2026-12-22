package es.uclm.rental_platform.service;

import es.uclm.rental_platform.domain.BookingStatus;
import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.repository.PropertyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class PropertyService {

    private static final double MAX_RATING = 5.0;

    private final PropertyRepository propertyRepository;

    public PropertyService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    @Transactional
    public Property registerProperty(Property property) {
        validatePropertyForRegistration(property);
        synchronizeSearchAttributes(property);
        return propertyRepository.save(property);
    }

    private void validatePropertyForRegistration(Property property) {
        if (property == null) {
            throw new IllegalArgumentException("El inmueble no puede ser nulo");
        }
        // 1. Validar si ya existe un inmueble con la misma dirección
        if (property.getAddress() != null && propertyRepository.existsByAddress(property.getAddress())) {
            throw new IllegalStateException("Ya existe un inmueble registrado con esa misma dirección.");
        }

        // 2. Lógica de negocio y validaciones
        if (property.getPricePerNight() < 0) {
            throw new IllegalArgumentException("El precio por noche no puede ser negativo");
        }
        if (property.getCapacity() <= 0) {
            throw new IllegalArgumentException("La capacidad debe ser mayor que 0");
        }
    }

    private void synchronizeSearchAttributes(Property property) {
        // Sincronización defensiva de atributos para búsqueda
        if (shouldCopy(property.getTitle(), property.getAddress())) {
            property.setTitle(property.getAddress());
        }
        if (shouldCopy(property.getCity(), property.getDestination())) {
            property.setCity(property.getDestination());
        }
        if (shouldCopy(property.getPropertyType(), property.getType())) {
            property.setPropertyType(property.getType());
        }
        if (property.getAvailable() == null) {
            property.setAvailable(true);
        }
    }

    private boolean shouldCopy(String target, String source) {
        return target == null && source != null;
    }

    public List<Property> getAllProperties() {
        return propertyRepository.findAll();
    }

    public Optional<Property> findById(Long propertyId) {
        return propertyRepository.findById(propertyId);
    }

    public List<Property> getAllAvailableProperties() {
        return propertyRepository.findByAvailableTrue();
    }

    public PropertySearchResult search(
            String destination,
            LocalDate checkin,
            LocalDate checkout,
            Integer guests,
            String propertyType,
            Double maxPrice,
            String q
    ) {
        return search(destination, checkin, checkout, guests, propertyType, maxPrice, null, null, q);
    }

    public PropertySearchResult search(
            String destination,
            LocalDate checkin,
            LocalDate checkout,
            Integer guests,
            String propertyType,
            Double maxPrice,
            Double minRating,
            String q
    ) {
        return search(destination, checkin, checkout, guests, propertyType, maxPrice, minRating, null, q);
    }

    public PropertySearchResult search(
            String destination,
            LocalDate checkin,
            LocalDate checkout,
            Integer guests,
            String propertyType,
            Double maxPrice,
            Double minRating,
            Integer minReviews,
            String q
    ) {
        String validationError = validateSearchFilters(checkin, checkout, guests, maxPrice, minRating, minReviews);
        if (validationError != null) {
            return PropertySearchResult.error(validationError);
        }

        // Normalización de cadenas de texto y valores numéricos
        String normalizedDestination = normalizeString(destination);
        String normalizedPropertyType = normalizeString(propertyType);
        String normalizedQ = normalizeString(q);
        Double normalizedMinRating = (minRating != null && minRating > 0.0) ? minRating : null;
        Integer normalizedMinReviews = (minReviews != null && minReviews > 0) ? minReviews : null;

        List<Property> results = propertyRepository.searchProperties(
                normalizedDestination,
                normalizedPropertyType,
                guests,
                maxPrice,
                normalizedMinRating,
                normalizedMinReviews,
                normalizedQ,
                checkin,
                checkout,
                BookingStatus.CONFIRMED
        );

        return PropertySearchResult.success(results);
    }

    private String validateSearchFilters(
            LocalDate checkin,
            LocalDate checkout,
            Integer guests,
            Double maxPrice,
            Double minRating,
            Integer minReviews
    ) {
        String dateError = validateDates(checkin, checkout);
        if (dateError != null) {
            return dateError;
        }
        return validateNumericFilters(guests, maxPrice, minRating, minReviews);
    }

    private String validateDates(LocalDate checkin, LocalDate checkout) {
        if (checkin != null && checkin.isBefore(LocalDate.now())) {
            return "La fecha de llegada no puede ser anterior a hoy.";
        }
        if (checkin != null && checkout != null && !checkout.isAfter(checkin)) {
            return "La fecha de salida debe ser posterior a la fecha de llegada.";
        }
        return null;
    }

    private String validateNumericFilters(
            Integer guests,
            Double maxPrice,
            Double minRating,
            Integer minReviews
    ) {
        String error;
        if (guests != null && guests < 1) {
            error = "El número de viajeros debe ser al menos 1.";
        } else if (maxPrice != null && maxPrice < 0) {
            error = "El precio máximo no puede ser negativo.";
        } else if (minRating != null && (minRating < 0.0 || minRating > MAX_RATING)) {
            error = "La valoración debe estar comprendida entre 0 y 5 estrellas.";
        } else if (minReviews != null && minReviews < 0) {
            error = "El número de reseñas no puede ser negativo.";
        } else {
            error = null;
        }
        return error;
    }

    public PropertySearchResult search(
            String destination,
            String checkin,
            String checkout,
            Integer guests,
            String propertyType,
            Double maxPrice,
            Double minRating,
            Integer minReviews,
            String q
    ) {
        return search(
                destination,
                parseDate(checkin),
                parseDate(checkout),
                guests,
                propertyType,
                maxPrice,
                minRating,
                minReviews,
                q
        );
    }

    public LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank() || "null".equalsIgnoreCase(dateStr.trim()) || "undefined".equalsIgnoreCase(dateStr.trim())) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private String normalizeString(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
