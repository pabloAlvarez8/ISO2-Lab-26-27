package es.uclm.rental_platform.service;

import es.uclm.rental_platform.domain.Booking;
import es.uclm.rental_platform.domain.BookingStatus;
import es.uclm.rental_platform.domain.Payment;
import es.uclm.rental_platform.domain.PaymentMethod;
import es.uclm.rental_platform.domain.PaymentStatus;
import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.repository.BookingRepository;
import es.uclm.rental_platform.repository.PaymentRepository;
import es.uclm.rental_platform.repository.PropertyRepository;
import es.uclm.rental_platform.service.exception.InvalidPaymentDataException;
import es.uclm.rental_platform.service.exception.PaymentNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class PaymentService {

    private static final BigDecimal DEFAULT_PAYMENT_AMOUNT = new BigDecimal("180.00");
    private static final int AMOUNT_SCALE = 2;
    private static final int CARD_LAST_DIGITS = 4;
    private static final int PHONE_LAST_DIGITS = 3;

    public record PaymentFormData(
            Booking booking,
            Property property,
            Long bookingId,
            Long propertyId,
            BigDecimal amount,
            String concept,
            List<Property> properties
    ) {}

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          BookingRepository bookingRepository,
                          PropertyRepository propertyRepository) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.propertyRepository = propertyRepository;
    }

    @Transactional
    public Payment processPayment(Long bookingId,
                                  Long propertyId,
                                  BigDecimal amount,
                                  String paymentMethodRaw,
                                  String concept,
                                  String holderName,
                                  String cardNumber,
                                  String expiryDate,
                                  String cvv,
                                  String bizumPhone,
                                  String paypalEmail) {

        validateAmount(amount);
        PaymentMethod paymentMethod = parsePaymentMethod(paymentMethodRaw);
        validateHolderName(holderName);

        String sanitizedReference = validateMethodFieldsAndBuildReference(
                paymentMethod, cardNumber, expiryDate, cvv, bizumPhone, paypalEmail
        );

        Booking booking = resolveBooking(bookingId);
        Property property = resolveProperty(booking, propertyId);
        String effectiveConcept = resolveEffectiveConcept(concept, booking, property);
        BigDecimal normalizedAmount = amount.setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);

        Payment payment = new Payment(
                normalizedAmount,
                paymentMethod,
                PaymentStatus.COMPLETADO,
                effectiveConcept,
                holderName.trim(),
                sanitizedReference,
                booking,
                property
        );

        confirmPendingBooking(booking);

        return paymentRepository.save(payment);
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidPaymentDataException("El importe del pago debe ser obligatorio y estrictamente mayor que 0 €.");
        }
    }

    private PaymentMethod parsePaymentMethod(String paymentMethodRaw) {
        if (paymentMethodRaw == null || paymentMethodRaw.isBlank()) {
            throw new InvalidPaymentDataException("Debes seleccionar un método de pago válido.");
        }
        try {
            return PaymentMethod.valueOf(paymentMethodRaw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InvalidPaymentDataException("El método de pago seleccionado no es válido.");
        }
    }

    private void validateHolderName(String holderName) {
        if (holderName == null || holderName.isBlank()) {
            throw new InvalidPaymentDataException("El nombre del titular del pago es obligatorio.");
        }
    }

    private Booking resolveBooking(Long bookingId) {
        if (bookingId == null) {
            return null;
        }
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new InvalidPaymentDataException("La reserva asociada no existe con ID: " + bookingId));
    }

    private Property resolveProperty(Booking booking, Long propertyId) {
        if (booking != null) {
            return booking.getProperty();
        }
        if (propertyId == null) {
            return null;
        }
        return propertyRepository.findById(propertyId)
                .orElseThrow(() -> new InvalidPaymentDataException("El alojamiento asociado no existe con ID: " + propertyId));
    }

    private String resolveEffectiveConcept(String concept, Booking booking, Property property) {
        return (concept != null && !concept.isBlank())
                ? concept.trim()
                : buildDefaultConcept(booking, property);
    }

    private void confirmPendingBooking(Booking booking) {
        if (booking != null && booking.getStatus() == BookingStatus.PENDING) {
            booking.setStatus(BookingStatus.CONFIRMED);
            bookingRepository.save(booking);
        }
    }

    private String validateMethodFieldsAndBuildReference(PaymentMethod method,
                                                         String cardNumber,
                                                         String expiryDate,
                                                         String cvv,
                                                         String bizumPhone,
                                                         String paypalEmail) {
        return switch (method) {
            case TARJETA -> validateCardAndBuildReference(cardNumber, expiryDate, cvv);
            case BIZUM -> validateBizumAndBuildReference(bizumPhone);
            case PAYPAL -> validatePaypalAndBuildReference(paypalEmail);
            case TRANSFERENCIA -> "Transferencia verificada";
        };
    }

    private String validateCardAndBuildReference(String cardNumber, String expiryDate, String cvv) {
        String cleanCard = cardNumber != null ? cardNumber.replaceAll("\\s+", "") : "";
        if (!cleanCard.matches("\\d{13,19}")) {
            throw new InvalidPaymentDataException("El número de tarjeta debe contener entre 13 y 19 dígitos numéricos.");
        }
        if (expiryDate == null || !expiryDate.trim().matches("(0[1-9]|1[0-2])/\\d{2}")) {
            throw new InvalidPaymentDataException("La fecha de caducidad de la tarjeta debe tener el formato MM/AA (ej. 12/28).");
        }
        if (cvv == null || !cvv.trim().matches("\\d{3,4}")) {
            throw new InvalidPaymentDataException("El código de seguridad CVV debe tener 3 o 4 dígitos.");
        }
        String lastFour = cleanCard.substring(cleanCard.length() - CARD_LAST_DIGITS);
        return "Tarjeta •••• " + lastFour;
    }

    private String validateBizumAndBuildReference(String bizumPhone) {
        String cleanPhone = bizumPhone != null ? bizumPhone.replaceAll("\\s+", "") : "";
        if (!cleanPhone.matches("\\+?\\d{9,12}")) {
            throw new InvalidPaymentDataException("El número de teléfono para Bizum debe tener al menos 9 dígitos válidos.");
        }
        String lastThree = cleanPhone.substring(cleanPhone.length() - PHONE_LAST_DIGITS);
        return "Bizum ••• " + lastThree;
    }

    private String validatePaypalAndBuildReference(String paypalEmail) {
        if (!isValidPaypalEmail(paypalEmail)) {
            throw new InvalidPaymentDataException("Debes indicar un correo electrónico válido para tu cuenta de PayPal.");
        }
        return "PayPal (" + paypalEmail.trim() + ")";
    }

    private boolean isValidPaypalEmail(String paypalEmail) {
        if (paypalEmail == null) {
            return false;
        }
        String trimmed = paypalEmail.trim();
        int atIndex = trimmed.indexOf('@');
        if (atIndex <= 0 || atIndex != trimmed.lastIndexOf('@')) {
            return false;
        }
        String domain = trimmed.substring(atIndex + 1);
        int dotIndex = domain.lastIndexOf('.');
        return dotIndex > 0
                && dotIndex < domain.length() - 1
                && trimmed.chars().noneMatch(Character::isWhitespace);
    }

    private String buildDefaultConcept(Booking booking, Property property) {
        if (booking != null && booking.getProperty() != null) {
            return "Reserva #" + booking.getId() + " - " + booking.getProperty().getTitle();
        }
        if (property != null) {
            return "Estancia en " + property.getTitle();
        }
        return "Reserva de alojamiento en AlohaRent";
    }

    @Transactional(readOnly = true)
    public PaymentFormData preparePaymentForm(Long bookingId,
                                              Long propertyId,
                                              BigDecimal amount,
                                              String concept) {
        Booking booking = bookingId != null ? bookingRepository.findById(bookingId).orElse(null) : null;
        Property property = resolveFormProperty(booking, bookingId, propertyId);
        BigDecimal effectiveAmount = resolveFormAmount(amount, booking, property);
        String effectiveConcept = resolveFormConcept(concept, booking, property);
        Long resolvedBookingId = booking != null ? booking.getId() : bookingId;
        Long resolvedPropertyId = property != null ? property.getId() : propertyId;
        List<Property> properties = propertyRepository.findAll();

        return new PaymentFormData(
                booking,
                property,
                resolvedBookingId,
                resolvedPropertyId,
                effectiveAmount,
                effectiveConcept,
                properties
        );
    }

    private Property resolveFormProperty(Booking booking, Long bookingId, Long propertyId) {
        if (booking != null) {
            return booking.getProperty();
        }
        if (bookingId == null && propertyId != null) {
            return propertyRepository.findById(propertyId).orElse(null);
        }
        return null;
    }

    private BigDecimal resolveFormAmount(BigDecimal amount, Booking booking, Property property) {
        if (amount != null) {
            return amount;
        }
        if (booking != null) {
            return BigDecimal.valueOf(booking.getTotalPrice()).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
        }
        if (property != null) {
            return BigDecimal.valueOf(property.getPricePerNight()).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
        }
        return DEFAULT_PAYMENT_AMOUNT;
    }

    private String resolveFormConcept(String concept, Booking booking, Property property) {
        if (concept != null && !concept.isBlank()) {
            return concept;
        }
        return buildDefaultConcept(booking, property);
    }

    @Transactional(readOnly = true)
    public List<Payment> getAllPayments() {
        return paymentRepository.findAllWithDetailsOrderByPaymentDateDesc();
    }

    @Transactional(readOnly = true)
    public Payment getPaymentById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Pago no encontrado con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Payment> getPaymentsByBooking(Long bookingId) {
        return paymentRepository.findByBookingIdOrderByPaymentDateDesc(bookingId);
    }

    @Transactional(readOnly = true)
    public List<Payment> getPaymentsByStatus(PaymentStatus status) {
        return paymentRepository.findByStatusOrderByPaymentDateDesc(status);
    }

    @Transactional(readOnly = true)
    public Set<Long> getPaidBookingIds(Collection<Long> bookingIds) {
        if (bookingIds == null || bookingIds.isEmpty()) {
            return Set.of();
        }
        return paymentRepository.findBookingIdsByStatusAndBookingIdIn(PaymentStatus.COMPLETADO, bookingIds);
    }
}

