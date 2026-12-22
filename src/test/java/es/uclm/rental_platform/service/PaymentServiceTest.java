package es.uclm.rental_platform.service;

import es.uclm.rental_platform.domain.Booking;
import es.uclm.rental_platform.domain.BookingStatus;
import es.uclm.rental_platform.domain.Payment;
import es.uclm.rental_platform.domain.PaymentMethod;
import es.uclm.rental_platform.domain.PaymentStatus;
import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.repository.BookingRepository;
import es.uclm.rental_platform.repository.PaymentRepository;
import es.uclm.rental_platform.repository.PropertyRepository;
import es.uclm.rental_platform.service.exception.InvalidPaymentDataException;
import es.uclm.rental_platform.service.exception.PaymentNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @InjectMocks
    private PaymentService paymentService;

    private Property property;
    private Booking pendingBooking;
    private Booking confirmedBooking;

    @BeforeEach
    void setUp() {
        User tenant = new User("Lucía Gómez", "lucia@example.com", "hashedPass", "TENANT");
        tenant.setId(1L);

        property = new Property("Ático Sol", 120.0, "Ático", "Madrid", 4, true);
        property.setId(10L);

        pendingBooking = new Booking(
                property, tenant,
                LocalDate.now().plusDays(2), LocalDate.now().plusDays(5),
                2, 360.0, BookingStatus.PENDING
        );
        pendingBooking.setId(20L);

        confirmedBooking = new Booking(
                property, tenant,
                LocalDate.now().plusDays(6), LocalDate.now().plusDays(8),
                2, 240.0, BookingStatus.CONFIRMED
        );
        confirmedBooking.setId(21L);
    }

    private void stubSaveReturnsArgument() {
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void processPayment_WhenValidCard_SavesCompletedPaymentWithMaskedReference() {
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                null, null, new BigDecimal("180.5"), "tarjeta", "  Estancia Madrid  ",
                "  Lucía Gómez  ", "4532 0150 1234 5678", "12/28", "123", null, null
        );

        assertEquals(new BigDecimal("180.50"), result.getAmount());
        assertEquals(PaymentMethod.TARJETA, result.getPaymentMethod());
        assertEquals(PaymentStatus.COMPLETADO, result.getStatus());
        assertEquals("Estancia Madrid", result.getConcept());
        assertEquals("Lucía Gómez", result.getHolderName());
        assertEquals("Tarjeta •••• 5678", result.getPaymentReference());
        assertNotNull(result.getPaymentDate());
        assertNull(result.getBooking());
        assertNull(result.getProperty());
    }

    @Test
    void processPayment_WhenValidBizum_SavesMaskedPhoneReference() {
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                null, null, new BigDecimal("90.00"), "BIZUM", "Pago móvil",
                "Lucía Gómez", null, null, null, "+34 600 123 456", null
        );

        assertEquals(PaymentMethod.BIZUM, result.getPaymentMethod());
        assertEquals("Bizum ••• 456", result.getPaymentReference());
        assertEquals(PaymentStatus.COMPLETADO, result.getStatus());
    }

    @Test
    void processPayment_WhenValidPayPal_SavesEmailReference() {
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                null, null, new BigDecimal("150.00"), "PAYPAL", "Pago PayPal",
                "Lucía Gómez", null, null, null, null, "  lucia@paypal.com  "
        );

        assertEquals(PaymentMethod.PAYPAL, result.getPaymentMethod());
        assertEquals("PayPal (lucia@paypal.com)", result.getPaymentReference());
    }

    @Test
    void processPayment_WhenValidTransfer_SavesTransferReference() {
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                null, null, new BigDecimal("250.00"), "TRANSFERENCIA", "",
                "Lucía Gómez", null, null, null, null, null
        );

        assertEquals(PaymentMethod.TRANSFERENCIA, result.getPaymentMethod());
        assertEquals("Transferencia verificada", result.getPaymentReference());
        assertEquals("Reserva de alojamiento en AlohaRent", result.getConcept());
    }

    @Test
    void processPayment_WhenPendingBooking_ConfirmsBookingAndBuildsDefaultConcept() {
        when(bookingRepository.findById(20L)).thenReturn(Optional.of(pendingBooking));
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                20L, null, new BigDecimal("360.00"), "TRANSFERENCIA", "   ",
                "Lucía Gómez", null, null, null, null, null
        );

        assertEquals(BookingStatus.CONFIRMED, pendingBooking.getStatus());
        assertEquals(pendingBooking, result.getBooking());
        assertEquals(property, result.getProperty());
        assertEquals("Reserva #20 - Ático Sol", result.getConcept());
        verify(bookingRepository).save(pendingBooking);
        verify(propertyRepository, never()).findById(any());
    }

    @Test
    void processPayment_WhenConfirmedBooking_DoesNotResaveBooking() {
        when(bookingRepository.findById(21L)).thenReturn(Optional.of(confirmedBooking));
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                21L, null, new BigDecimal("240.00"), "TRANSFERENCIA", "Concepto personalizado",
                "Lucía Gómez", null, null, null, null, null
        );

        assertEquals(BookingStatus.CONFIRMED, confirmedBooking.getStatus());
        assertEquals("Concepto personalizado", result.getConcept());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void processPayment_WhenBookingHasNoPropertyAndConceptIsNull_UsesGenericConcept() {
        pendingBooking.setProperty(null);
        when(bookingRepository.findById(20L)).thenReturn(Optional.of(pendingBooking));
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                20L, null, new BigDecimal("100.00"), "TRANSFERENCIA", null,
                "Lucía Gómez", null, null, null, null, null
        );

        assertEquals("Reserva de alojamiento en AlohaRent", result.getConcept());
    }

    @Test
    void processPayment_WhenPropertyProvidedWithoutBooking_UsesPropertyAndDefaultConcept() {
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(property));
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                null, 10L, new BigDecimal("120.00"), "TRANSFERENCIA", null,
                "Lucía Gómez", null, null, null, null, null
        );

        assertNull(result.getBooking());
        assertEquals(property, result.getProperty());
        assertEquals("Estancia en Ático Sol", result.getConcept());
    }

    @Test
    void processPayment_WhenAmountIsNull_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, null, "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenAmountIsZero_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, BigDecimal.ZERO, "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
    }

    @Test
    void processPayment_WhenAmountIsNegative_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("-5.00"), "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
    }

    @Test
    void processPayment_WhenMethodIsNull_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), null, "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
    }

    @Test
    void processPayment_WhenMethodIsBlank_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "   ", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
    }

    @Test
    void processPayment_WhenMethodIsUnknown_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "CRYPTO", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
    }

    @Test
    void processPayment_WhenHolderNameIsNull_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TRANSFERENCIA", "Test",
                null, null, null, null, null, null
        ));
    }

    @Test
    void processPayment_WhenHolderNameIsBlank_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TRANSFERENCIA", "Test",
                "   ", null, null, null, null, null
        ));
    }

    @Test
    void processPayment_WhenCardNumberIsNull_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", null, "12/28", "123", null, null
        ));
    }

    @Test
    void processPayment_WhenCardNumberIsInvalid_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "12345", "12/28", "123", null, null
        ));
    }

    @Test
    void processPayment_WhenCardExpiryIsNull_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "4532015012345678", null, "123", null, null
        ));
    }

    @Test
    void processPayment_WhenCardExpiryIsInvalid_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "4532015012345678", "13/28", "123", null, null
        ));
    }

    @Test
    void processPayment_WhenCardCvvIsNull_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "4532015012345678", "12/28", null, null, null
        ));
    }

    @Test
    void processPayment_WhenCardCvvIsInvalid_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "4532015012345678", "12/28", "12", null, null
        ));
    }

    @Test
    void processPayment_WhenBizumPhoneIsNull_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "BIZUM", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
    }

    @Test
    void processPayment_WhenBizumPhoneIsInvalid_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "BIZUM", "Test",
                "Lucía Gómez", null, null, null, "12345", null
        ));
    }

    @Test
    void processPayment_WhenPayPalEmailIsNull_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "PAYPAL", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
    }

    @Test
    void processPayment_WhenPayPalEmailIsInvalid_ThrowsInvalidPaymentDataException() {
        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "PAYPAL", "Test",
                "Lucía Gómez", null, null, null, null, "invalid-email"
        ));
    }

    @Test
    void processPayment_WhenBookingNotFound_ThrowsInvalidPaymentDataException() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                99L, null, new BigDecimal("50.00"), "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void processPayment_WhenPropertyNotFound_ThrowsInvalidPaymentDataException() {
        when(propertyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, 99L, new BigDecimal("50.00"), "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void getAllPayments_ReturnsPaymentsFromRepository() {
        Payment payment = new Payment(
                new BigDecimal("100.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                "Test", "Lucía Gómez", "Tarjeta •••• 5678", null, property
        );
        when(paymentRepository.findAllWithDetailsOrderByPaymentDateDesc()).thenReturn(List.of(payment));

        List<Payment> result = paymentService.getAllPayments();

        assertEquals(1, result.size());
        assertEquals(payment, result.get(0));
    }

    @Test
    void getPaymentById_WhenExists_ReturnsPayment() {
        Payment payment = new Payment();
        payment.setId(5L);
        when(paymentRepository.findById(5L)).thenReturn(Optional.of(payment));

        Payment result = paymentService.getPaymentById(5L);

        assertEquals(5L, result.getId());
    }

    @Test
    void getPaymentById_WhenMissing_ThrowsPaymentNotFoundException() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class, () -> paymentService.getPaymentById(99L));
    }

    @Test
    void getPaymentsByBooking_ReturnsMatchingPayments() {
        Payment payment = new Payment(
                new BigDecimal("360.00"), PaymentMethod.BIZUM, PaymentStatus.COMPLETADO,
                "Reserva", "Lucía Gómez", "Bizum ••• 456", pendingBooking, property
        );
        when(paymentRepository.findByBookingIdOrderByPaymentDateDesc(20L)).thenReturn(List.of(payment));

        List<Payment> result = paymentService.getPaymentsByBooking(20L);

        assertEquals(1, result.size());
        assertEquals(pendingBooking, result.get(0).getBooking());
    }

    @Test
    void getPaymentsByStatus_ReturnsMatchingPayments() {
        Payment payment = new Payment(
                new BigDecimal("120.00"), PaymentMethod.PAYPAL, null,
                "Pendiente", "Lucía Gómez", "PayPal (a@b.com)", null, property
        );
        when(paymentRepository.findByStatusOrderByPaymentDateDesc(PaymentStatus.PENDIENTE))
                .thenReturn(List.of(payment));

        List<Payment> result = paymentService.getPaymentsByStatus(PaymentStatus.PENDIENTE);

        assertEquals(1, result.size());
        assertEquals(PaymentStatus.PENDIENTE, result.get(0).getStatus());
    }

    @Test
    void paymentEntity_DefaultConstructorAndSetters_StoreValuesAndDisplayName() {
        LocalDateTime now = LocalDateTime.now();
        Payment payment = new Payment();
        payment.setId(1L);
        payment.setAmount(new BigDecimal("75.00"));
        payment.setPaymentMethod(PaymentMethod.TARJETA);
        payment.setStatus(PaymentStatus.RECHAZADO);
        payment.setPaymentDate(now);
        payment.setConcept("Estancia corta");
        payment.setHolderName("Mario López");
        payment.setPaymentReference("Tarjeta •••• 1111");
        payment.setBooking(pendingBooking);
        payment.setProperty(property);

        assertEquals(1L, payment.getId());
        assertEquals(new BigDecimal("75.00"), payment.getAmount());
        assertEquals(PaymentMethod.TARJETA, payment.getPaymentMethod());
        assertEquals("Tarjeta de crédito/débito", payment.getPaymentMethod().getDisplayName());
        assertEquals(PaymentStatus.RECHAZADO, payment.getStatus());
        assertEquals(now, payment.getPaymentDate());
        assertEquals("Estancia corta", payment.getConcept());
        assertEquals("Mario López", payment.getHolderName());
        assertEquals("Tarjeta •••• 1111", payment.getPaymentReference());
        assertEquals(pendingBooking, payment.getBooking());
        assertEquals(property, payment.getProperty());
    }
}
