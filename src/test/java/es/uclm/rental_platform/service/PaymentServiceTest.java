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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
    void processPayment_WhenValidCard_SavesNormalizedCompletedPayment() {
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                null, null, new BigDecimal("180.555"), "  tarjeta  ", "  Estancia Madrid  ",
                "  Lucía Gómez  ", "4532 0150 1234 5678", "12/28", "1234", null, null
        );

        assertEquals(new BigDecimal("180.56"), result.getAmount());
        assertEquals(PaymentMethod.TARJETA, result.getPaymentMethod());
        assertEquals(PaymentStatus.COMPLETADO, result.getStatus());
        assertEquals("Estancia Madrid", result.getConcept());
        assertEquals("Lucía Gómez", result.getHolderName());
        assertEquals("Tarjeta •••• 5678", result.getPaymentReference());
        assertNotNull(result.getPaymentDate());
        assertNull(result.getBooking());
        assertNull(result.getProperty());
        verify(paymentRepository).save(result);
        verifyNoInteractions(bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenValidBizum_SavesMaskedPhoneReference() {
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                null, null, new BigDecimal("90.00"), "BIZUM", "Pago móvil",
                "Lucía Gómez", null, null, null, "+34 600 123 456", null
        );

        assertEquals(new BigDecimal("90.00"), result.getAmount());
        assertEquals(PaymentMethod.BIZUM, result.getPaymentMethod());
        assertEquals("Bizum ••• 456", result.getPaymentReference());
        assertEquals(PaymentStatus.COMPLETADO, result.getStatus());
        verify(paymentRepository).save(result);
    }

    @Test
    void processPayment_WhenValidPayPal_SavesTrimmedEmailReference() {
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                null, null, new BigDecimal("150.00"), "PAYPAL", "Pago PayPal",
                "Lucía Gómez", null, null, null, null, "  lucia@paypal.com  "
        );

        assertEquals(new BigDecimal("150.00"), result.getAmount());
        assertEquals(PaymentMethod.PAYPAL, result.getPaymentMethod());
        assertEquals("PayPal (lucia@paypal.com)", result.getPaymentReference());
        assertEquals(PaymentStatus.COMPLETADO, result.getStatus());
        verify(paymentRepository).save(result);
    }

    @Test
    void processPayment_WhenValidTransferWithoutConcept_SavesDefaultConcept() {
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                null, null, new BigDecimal("250.00"), "TRANSFERENCIA", "",
                "Lucía Gómez", null, null, null, null, null
        );

        assertEquals(new BigDecimal("250.00"), result.getAmount());
        assertEquals(PaymentMethod.TRANSFERENCIA, result.getPaymentMethod());
        assertEquals("Transferencia verificada", result.getPaymentReference());
        assertEquals("Reserva de alojamiento en AlohaRent", result.getConcept());
        verify(paymentRepository).save(result);
    }

    @Test
    void processPayment_WhenPendingBooking_ConfirmsBookingAndPrioritizesBookingProperty() {
        when(bookingRepository.findById(20L)).thenReturn(Optional.of(pendingBooking));
        stubSaveReturnsArgument();

        Payment result = paymentService.processPayment(
                20L, 999L, new BigDecimal("360.00"), "TRANSFERENCIA", "   ",
                "Lucía Gómez", null, null, null, null, null
        );

        assertEquals(BookingStatus.CONFIRMED, pendingBooking.getStatus());
        assertSame(pendingBooking, result.getBooking());
        assertSame(property, result.getProperty());
        assertEquals("Reserva #20 - Ático Sol", result.getConcept());
        verify(bookingRepository).findById(20L);
        verify(bookingRepository).save(pendingBooking);
        verifyNoInteractions(propertyRepository);
        verify(paymentRepository).save(result);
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
        assertSame(confirmedBooking, result.getBooking());
        assertEquals("Concepto personalizado", result.getConcept());
        verify(bookingRepository).findById(21L);
        verify(bookingRepository, never()).save(any());
        verify(paymentRepository).save(result);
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

        assertNull(result.getProperty());
        assertEquals("Reserva de alojamiento en AlohaRent", result.getConcept());
        verify(bookingRepository).save(pendingBooking);
        verify(paymentRepository).save(result);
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
        assertSame(property, result.getProperty());
        assertEquals("Estancia en Ático Sol", result.getConcept());
        verify(propertyRepository).findById(10L);
        verifyNoInteractions(bookingRepository);
        verify(paymentRepository).save(result);
    }

    @Test
    void processPayment_WhenAmountIsNull_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, null, "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("El importe del pago debe ser obligatorio y estrictamente mayor que 0 €.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenAmountIsZero_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, BigDecimal.ZERO, "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("El importe del pago debe ser obligatorio y estrictamente mayor que 0 €.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenAmountIsNegative_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("-5.00"), "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("El importe del pago debe ser obligatorio y estrictamente mayor que 0 €.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenMethodIsNull_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), null, "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("Debes seleccionar un método de pago válido.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenMethodIsBlank_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "   ", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("Debes seleccionar un método de pago válido.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenMethodIsUnknown_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "CRYPTO", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("El método de pago seleccionado no es válido.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenHolderNameIsNull_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TRANSFERENCIA", "Test",
                null, null, null, null, null, null
        ));
        assertEquals("El nombre del titular del pago es obligatorio.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenHolderNameIsBlank_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TRANSFERENCIA", "Test",
                "   ", null, null, null, null, null
        ));
        assertEquals("El nombre del titular del pago es obligatorio.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenCardNumberIsNull_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", null, "12/28", "123", null, null
        ));
        assertEquals("El número de tarjeta debe contener entre 13 y 19 dígitos numéricos.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenCardNumberIsInvalid_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "123456789012", "12/28", "123", null, null
        ));
        assertEquals("El número de tarjeta debe contener entre 13 y 19 dígitos numéricos.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenCardExpiryIsNull_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "4532015012345678", null, "123", null, null
        ));
        assertEquals("La fecha de caducidad de la tarjeta debe tener el formato MM/AA (ej. 12/28).", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenCardExpiryIsInvalid_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "4532015012345678", "13/28", "123", null, null
        ));
        assertEquals("La fecha de caducidad de la tarjeta debe tener el formato MM/AA (ej. 12/28).", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenCardCvvIsNull_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "4532015012345678", "12/28", null, null, null
        ));
        assertEquals("El código de seguridad CVV debe tener 3 o 4 dígitos.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenCardCvvIsInvalid_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "TARJETA", "Test",
                "Lucía Gómez", "4532015012345678", "12/28", "12345", null, null
        ));
        assertEquals("El código de seguridad CVV debe tener 3 o 4 dígitos.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenBizumPhoneIsNull_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "BIZUM", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("El número de teléfono para Bizum debe tener al menos 9 dígitos válidos.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenBizumPhoneIsInvalid_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "BIZUM", "Test",
                "Lucía Gómez", null, null, null, "12345678", null
        ));
        assertEquals("El número de teléfono para Bizum debe tener al menos 9 dígitos válidos.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenPayPalEmailIsNull_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "PAYPAL", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("Debes indicar un correo electrónico válido para tu cuenta de PayPal.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenPayPalEmailIsInvalid_ThrowsInvalidPaymentDataException() {
        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, null, new BigDecimal("50.00"), "PAYPAL", "Test",
                "Lucía Gómez", null, null, null, null, "invalid-email"
        ));
        assertEquals("Debes indicar un correo electrónico válido para tu cuenta de PayPal.", ex.getMessage());
        verifyNoInteractions(paymentRepository, bookingRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenBookingNotFound_ThrowsInvalidPaymentDataException() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());

        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                99L, null, new BigDecimal("50.00"), "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("La reserva asociada no existe con ID: 99", ex.getMessage());
        verify(bookingRepository).findById(99L);
        verify(bookingRepository, never()).save(any());
        verifyNoInteractions(paymentRepository, propertyRepository);
    }

    @Test
    void processPayment_WhenPropertyNotFound_ThrowsInvalidPaymentDataException() {
        when(propertyRepository.findById(99L)).thenReturn(Optional.empty());

        InvalidPaymentDataException ex = assertThrows(InvalidPaymentDataException.class, () -> paymentService.processPayment(
                null, 99L, new BigDecimal("50.00"), "TRANSFERENCIA", "Test",
                "Lucía Gómez", null, null, null, null, null
        ));
        assertEquals("El alojamiento asociado no existe con ID: 99", ex.getMessage());
        verify(propertyRepository).findById(99L);
        verifyNoInteractions(paymentRepository, bookingRepository);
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
        assertSame(payment, result.get(0));
        verify(paymentRepository).findAllWithDetailsOrderByPaymentDateDesc();
    }

    @Test
    void getPaymentById_WhenExists_ReturnsPayment() {
        Payment payment = new Payment();
        payment.setId(5L);
        when(paymentRepository.findById(5L)).thenReturn(Optional.of(payment));

        Payment result = paymentService.getPaymentById(5L);

        assertSame(payment, result);
        assertEquals(5L, result.getId());
        verify(paymentRepository).findById(5L);
    }

    @Test
    void getPaymentById_WhenMissing_ThrowsPaymentNotFoundException() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        PaymentNotFoundException ex = assertThrows(PaymentNotFoundException.class, () -> paymentService.getPaymentById(99L));
        assertEquals("Pago no encontrado con ID: 99", ex.getMessage());
        verify(paymentRepository).findById(99L);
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
        assertSame(payment, result.get(0));
        verify(paymentRepository).findByBookingIdOrderByPaymentDateDesc(20L);
    }

    @Test
    void getPaymentsByBooking_WhenNoneExist_ReturnsEmptyList() {
        when(paymentRepository.findByBookingIdOrderByPaymentDateDesc(99L)).thenReturn(List.of());

        List<Payment> result = paymentService.getPaymentsByBooking(99L);

        assertTrue(result.isEmpty());
        verify(paymentRepository).findByBookingIdOrderByPaymentDateDesc(99L);
    }

    @Test
    void getPaymentsByStatus_ReturnsMatchingPayments() {
        Payment payment = new Payment(
                new BigDecimal("120.00"), PaymentMethod.PAYPAL, PaymentStatus.PENDIENTE,
                "Pendiente", "Lucía Gómez", "PayPal (a@b.com)", null, property
        );
        when(paymentRepository.findByStatusOrderByPaymentDateDesc(PaymentStatus.PENDIENTE))
                .thenReturn(List.of(payment));

        List<Payment> result = paymentService.getPaymentsByStatus(PaymentStatus.PENDIENTE);

        assertEquals(1, result.size());
        assertSame(payment, result.get(0));
        verify(paymentRepository).findByStatusOrderByPaymentDateDesc(PaymentStatus.PENDIENTE);
    }

    @Test
    void paymentConstructor_WhenStatusIsNull_DefaultsToPendiente() {
        Payment payment = new Payment(
                new BigDecimal("120.00"), PaymentMethod.PAYPAL, null,
                "Pendiente", "Lucía Gómez", "PayPal (a@b.com)", null, property
        );

        assertEquals(PaymentStatus.PENDIENTE, payment.getStatus());
        assertNotNull(payment.getPaymentDate());
    }

    @Test
    void paymentEntity_DefaultConstructorAndSetters_StoreValuesAndDisplayName() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 22, 10, 30);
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
        assertSame(pendingBooking, payment.getBooking());
        assertSame(property, payment.getProperty());
    }

    @Test
    void preparePaymentForm_WhenNoParams_ReturnsDefaultAmountConceptAndProperties() {
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(null, null, null, null);

        assertNull(data.booking());
        assertNull(data.property());
        assertNull(data.bookingId());
        assertNull(data.propertyId());
        assertEquals(new BigDecimal("180.00"), data.amount());
        assertEquals("Reserva de alojamiento en AlohaRent", data.concept());
        assertEquals(List.of(property), data.properties());
        verify(propertyRepository).findAll();
        verifyNoInteractions(bookingRepository, paymentRepository);
    }

    @Test
    void preparePaymentForm_WhenCustomAmountAndConceptWithoutIds_KeepsCustomValues() {
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(
                null, null, new BigDecimal("210.00"), "Fianza estancia"
        );

        assertEquals(new BigDecimal("210.00"), data.amount());
        assertEquals("Fianza estancia", data.concept());
    }

    @Test
    void preparePaymentForm_WhenBlankConceptWithoutIds_UsesDefaultConcept() {
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(null, null, null, "   ");

        assertEquals(new BigDecimal("180.00"), data.amount());
        assertEquals("Reserva de alojamiento en AlohaRent", data.concept());
    }

    @Test
    void preparePaymentForm_WhenBookingExists_UsesBookingAmountAndConcept() {
        when(bookingRepository.findById(20L)).thenReturn(Optional.of(pendingBooking));
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(20L, null, null, null);

        assertSame(pendingBooking, data.booking());
        assertSame(property, data.property());
        assertEquals(20L, data.bookingId());
        assertEquals(10L, data.propertyId());
        assertEquals(new BigDecimal("360.00"), data.amount());
        assertEquals("Reserva #20 - Ático Sol", data.concept());
        verify(bookingRepository).findById(20L);
        verify(propertyRepository).findAll();
    }

    @Test
    void preparePaymentForm_WhenBookingExistsWithCustomParams_KeepsCustomValues() {
        when(bookingRepository.findById(20L)).thenReturn(Optional.of(pendingBooking));
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(
                20L, null, new BigDecimal("200.00"), "Señal reserva"
        );

        assertEquals(new BigDecimal("200.00"), data.amount());
        assertEquals("Señal reserva", data.concept());
    }

    @Test
    void preparePaymentForm_WhenBookingExistsWithBlankConcept_UsesDefaultBookingConcept() {
        when(bookingRepository.findById(20L)).thenReturn(Optional.of(pendingBooking));
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(20L, null, null, "   ");

        assertEquals("Reserva #20 - Ático Sol", data.concept());
    }

    @Test
    void preparePaymentForm_WhenBookingNotFound_UsesDefaultsAndPreservesBookingId() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(99L, null, null, null);

        assertNull(data.booking());
        assertNull(data.property());
        assertEquals(99L, data.bookingId());
        assertEquals(new BigDecimal("180.00"), data.amount());
        assertEquals("Reserva de alojamiento en AlohaRent", data.concept());
        verify(bookingRepository).findById(99L);
    }

    @Test
    void preparePaymentForm_WhenPropertyExists_UsesPropertyPriceAndConcept() {
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(property));
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(null, 10L, null, null);

        assertNull(data.booking());
        assertSame(property, data.property());
        assertEquals(10L, data.propertyId());
        assertEquals(new BigDecimal("120.00"), data.amount());
        assertEquals("Estancia en Ático Sol", data.concept());
        verify(propertyRepository).findById(10L);
    }

    @Test
    void preparePaymentForm_WhenPropertyExistsWithCustomParams_KeepsCustomValues() {
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(property));
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(
                null, 10L, new BigDecimal("240.00"), "Dos noches"
        );

        assertEquals(new BigDecimal("240.00"), data.amount());
        assertEquals("Dos noches", data.concept());
    }

    @Test
    void preparePaymentForm_WhenPropertyExistsWithBlankConcept_UsesDefaultPropertyConcept() {
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(property));
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(null, 10L, null, "   ");

        assertEquals("Estancia en Ático Sol", data.concept());
    }

    @Test
    void preparePaymentForm_WhenPropertyNotFound_UsesDefaultsAndPreservesPropertyId() {
        when(propertyRepository.findById(99L)).thenReturn(Optional.empty());
        when(propertyRepository.findAll()).thenReturn(List.of(property));

        PaymentService.PaymentFormData data = paymentService.preparePaymentForm(null, 99L, null, null);

        assertNull(data.property());
        assertEquals(99L, data.propertyId());
        assertEquals(new BigDecimal("180.00"), data.amount());
        assertEquals("Reserva de alojamiento en AlohaRent", data.concept());
        verify(propertyRepository).findById(99L);
    }

    @Test
    void getPaidBookingIds_WhenNullOrEmpty_ReturnsEmptySetWithoutQueryingRepository() {
        assertEquals(Set.of(), paymentService.getPaidBookingIds(null));
        assertEquals(Set.of(), paymentService.getPaidBookingIds(List.of()));
        verifyNoInteractions(paymentRepository);
    }

    @Test
    void getPaidBookingIds_WhenIdsProvided_ReturnsCompletedBookingIds() {
        List<Long> bookingIds = List.of(1L, 2L, 3L);
        when(paymentRepository.findBookingIdsByStatusAndBookingIdIn(PaymentStatus.COMPLETADO, bookingIds))
                .thenReturn(Set.of(1L, 3L));

        Set<Long> paidIds = paymentService.getPaidBookingIds(bookingIds);

        assertEquals(Set.of(1L, 3L), paidIds);
        verify(paymentRepository).findBookingIdsByStatusAndBookingIdIn(PaymentStatus.COMPLETADO, bookingIds);
    }
}
