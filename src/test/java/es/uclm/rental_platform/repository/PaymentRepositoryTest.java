package es.uclm.rental_platform.repository;

import es.uclm.rental_platform.domain.Booking;
import es.uclm.rental_platform.domain.BookingStatus;
import es.uclm.rental_platform.domain.Payment;
import es.uclm.rental_platform.domain.PaymentMethod;
import es.uclm.rental_platform.domain.PaymentStatus;
import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.persistence.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class PaymentRepositoryTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Property firstProperty;
    private Property secondProperty;
    private Booking firstBooking;
    private Booking secondBooking;

    @BeforeEach
    void setUp() {
        User tenant = new User("Lucía Gómez", "lucia@example.com", "hashedPass", "TENANT");
        entityManager.persistAndFlush(tenant);

        firstProperty = new Property("Ático Sol", 120.0, "Ático", "Madrid", 4, true);
        entityManager.persistAndFlush(firstProperty);

        secondProperty = new Property("Casa Mar", 95.0, "Casa", "Valencia", 5, true);
        entityManager.persistAndFlush(secondProperty);

        firstBooking = new Booking(
                firstProperty, tenant,
                LocalDate.now().plusDays(2), LocalDate.now().plusDays(5),
                2, 360.0, BookingStatus.CONFIRMED
        );
        entityManager.persistAndFlush(firstBooking);

        secondBooking = new Booking(
                secondProperty, tenant,
                LocalDate.now().plusDays(10), LocalDate.now().plusDays(12),
                2, 190.0, BookingStatus.PENDING
        );
        entityManager.persistAndFlush(secondBooking);
    }

    private Payment savePayment(BigDecimal amount,
                                PaymentMethod method,
                                PaymentStatus status,
                                String concept,
                                String holderName,
                                String paymentReference,
                                Booking booking,
                                Property property,
                                LocalDateTime paymentDate) {
        Payment payment = new Payment(amount, method, status, concept, holderName, paymentReference, booking, property);
        payment.setPaymentDate(paymentDate);
        return entityManager.persistAndFlush(payment);
    }

    private void assertPaymentMatches(Payment expected, Payment actual) {
        assertEquals(expected.getId(), actual.getId());
        assertEquals(0, expected.getAmount().compareTo(actual.getAmount()));
        assertEquals(expected.getPaymentMethod(), actual.getPaymentMethod());
        assertEquals(expected.getStatus(), actual.getStatus());
        assertEquals(expected.getConcept(), actual.getConcept());
        assertEquals(expected.getHolderName(), actual.getHolderName());
        assertEquals(expected.getPaymentReference(), actual.getPaymentReference());
        assertEquals(expected.getPaymentDate(), actual.getPaymentDate());
        if (expected.getBooking() == null) {
            assertNull(actual.getBooking());
        } else {
            assertEquals(expected.getBooking().getId(), actual.getBooking().getId());
        }
        if (expected.getProperty() == null) {
            assertNull(actual.getProperty());
        } else {
            assertEquals(expected.getProperty().getId(), actual.getProperty().getId());
        }
    }

    @Test
    void findAllWithDetailsOrderByPaymentDateDesc_ReturnsNewestFirstWithDetails() {
        Payment older = savePayment(
                new BigDecimal("120.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                "Pago antiguo", "Lucía Gómez", "Tarjeta •••• 5678",
                firstBooking, firstProperty, LocalDateTime.of(2026, 12, 18, 10, 0)
        );
        Payment newer = savePayment(
                new BigDecimal("190.50"), PaymentMethod.BIZUM, PaymentStatus.PENDIENTE,
                "Pago reciente", "Mario López", "Bizum ••• 456",
                null, null, LocalDateTime.of(2026, 12, 20, 15, 30)
        );

        entityManager.clear();

        List<Payment> result = paymentRepository.findAllWithDetailsOrderByPaymentDateDesc();

        assertEquals(2, result.size());
        assertPaymentMatches(newer, result.get(0));
        assertPaymentMatches(older, result.get(1));
        assertEquals(BookingStatus.CONFIRMED, result.get(1).getBooking().getStatus());
        assertEquals("Ático Sol", result.get(1).getProperty().getTitle());
    }

    @Test
    void findAllWithDetailsOrderByPaymentDateDesc_WhenEmpty_ReturnsEmptyList() {
        entityManager.clear();

        List<Payment> result = paymentRepository.findAllWithDetailsOrderByPaymentDateDesc();

        assertTrue(result.isEmpty());
    }

    @Test
    void findAllByOrderByPaymentDateDesc_ReturnsNewestFirst() {
        Payment older = savePayment(
                new BigDecimal("100.00"), PaymentMethod.PAYPAL, PaymentStatus.COMPLETADO,
                "Primero", "Lucía Gómez", "PayPal (lucia@example.com)",
                firstBooking, firstProperty, LocalDateTime.of(2026, 12, 15, 9, 0)
        );
        Payment newer = savePayment(
                new BigDecimal("200.00"), PaymentMethod.TRANSFERENCIA, PaymentStatus.RECHAZADO,
                "Segundo", "Elena Torres", "Transferencia verificada",
                secondBooking, secondProperty, LocalDateTime.of(2026, 12, 21, 18, 45)
        );

        entityManager.clear();

        List<Payment> result = paymentRepository.findAllByOrderByPaymentDateDesc();

        assertEquals(2, result.size());
        assertPaymentMatches(newer, result.get(0));
        assertPaymentMatches(older, result.get(1));
    }

    @Test
    void findAllByOrderByPaymentDateDesc_WhenEmpty_ReturnsEmptyList() {
        entityManager.clear();

        List<Payment> result = paymentRepository.findAllByOrderByPaymentDateDesc();

        assertTrue(result.isEmpty());
    }

    @Test
    void findByStatusOrderByPaymentDateDesc_FiltersByStatusAndOrdersDesc() {
        Payment older = savePayment(
                new BigDecimal("100.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                "Completado antiguo", "Lucía Gómez", "Tarjeta •••• 1111",
                firstBooking, firstProperty, LocalDateTime.of(2026, 12, 17, 11, 0)
        );
        Payment newer = savePayment(
                new BigDecimal("150.00"), PaymentMethod.BIZUM, PaymentStatus.COMPLETADO,
                "Completado reciente", "Carlos Ruiz", "Bizum ••• 789",
                secondBooking, secondProperty, LocalDateTime.of(2026, 12, 20, 12, 0)
        );
        savePayment(
                new BigDecimal("200.00"), PaymentMethod.TRANSFERENCIA, PaymentStatus.RECHAZADO,
                "Rechazado", "Ana Gil", "Transferencia verificada",
                firstBooking, firstProperty, LocalDateTime.of(2026, 12, 22, 8, 0)
        );

        entityManager.clear();

        List<Payment> result = paymentRepository.findByStatusOrderByPaymentDateDesc(PaymentStatus.COMPLETADO);

        assertEquals(2, result.size());
        assertPaymentMatches(newer, result.get(0));
        assertPaymentMatches(older, result.get(1));
    }

    @Test
    void findByStatusOrderByPaymentDateDesc_WhenNoPaymentsMatch_ReturnsEmptyList() {
        savePayment(
                new BigDecimal("100.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                "Completado", "Lucía Gómez", "Tarjeta •••• 1111",
                firstBooking, firstProperty, LocalDateTime.of(2026, 12, 20, 10, 0)
        );

        entityManager.clear();

        List<Payment> result = paymentRepository.findByStatusOrderByPaymentDateDesc(PaymentStatus.RECHAZADO);

        assertTrue(result.isEmpty());
    }

    @Test
    void findByBookingIdOrderByPaymentDateDesc_FiltersByBookingAndOrdersDesc() {
        Payment older = savePayment(
                new BigDecimal("100.00"), PaymentMethod.TARJETA, PaymentStatus.PENDIENTE,
                "Reserva 1 intento 1", "Lucía Gómez", "Tarjeta •••• 2222",
                firstBooking, firstProperty, LocalDateTime.of(2026, 12, 19, 8, 0)
        );
        Payment newer = savePayment(
                new BigDecimal("360.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                "Reserva 1 intento 2", "Lucía Gómez", "Tarjeta •••• 3333",
                firstBooking, firstProperty, LocalDateTime.of(2026, 12, 19, 14, 0)
        );
        savePayment(
                new BigDecimal("190.00"), PaymentMethod.PAYPAL, PaymentStatus.COMPLETADO,
                "Reserva 2", "Mario López", "PayPal (mario@example.com)",
                secondBooking, secondProperty, LocalDateTime.of(2026, 12, 22, 9, 0)
        );

        entityManager.clear();

        List<Payment> result = paymentRepository.findByBookingIdOrderByPaymentDateDesc(firstBooking.getId());

        assertEquals(2, result.size());
        assertPaymentMatches(newer, result.get(0));
        assertPaymentMatches(older, result.get(1));
    }

    @Test
    void findByBookingIdOrderByPaymentDateDesc_WhenNoPaymentsExist_ReturnsEmptyList() {
        savePayment(
                new BigDecimal("190.00"), PaymentMethod.PAYPAL, PaymentStatus.COMPLETADO,
                "Otro pago", "Mario López", "PayPal (mario@example.com)",
                secondBooking, secondProperty, LocalDateTime.of(2026, 12, 22, 9, 0)
        );

        entityManager.clear();

        List<Payment> result = paymentRepository.findByBookingIdOrderByPaymentDateDesc(999999L);

        assertTrue(result.isEmpty());
    }

    @Test
    void findByPropertyIdOrderByPaymentDateDesc_FiltersByPropertyAndOrdersDesc() {
        Payment older = savePayment(
                new BigDecimal("95.00"), PaymentMethod.BIZUM, PaymentStatus.COMPLETADO,
                "Casa Mar antiguo", "Ana Gil", "Bizum ••• 111",
                secondBooking, secondProperty, LocalDateTime.of(2026, 12, 16, 10, 0)
        );
        Payment newer = savePayment(
                new BigDecimal("190.00"), PaymentMethod.TRANSFERENCIA, PaymentStatus.COMPLETADO,
                "Casa Mar reciente", "Ana Gil", "Transferencia verificada",
                secondBooking, secondProperty, LocalDateTime.of(2026, 12, 21, 16, 0)
        );
        savePayment(
                new BigDecimal("120.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                "Ático Sol", "Lucía Gómez", "Tarjeta •••• 4444",
                firstBooking, firstProperty, LocalDateTime.of(2026, 12, 22, 11, 0)
        );

        entityManager.clear();

        List<Payment> result = paymentRepository.findByPropertyIdOrderByPaymentDateDesc(secondProperty.getId());

        assertEquals(2, result.size());
        assertPaymentMatches(newer, result.get(0));
        assertPaymentMatches(older, result.get(1));
    }

    @Test
    void findByPropertyIdOrderByPaymentDateDesc_WhenNoPaymentsExist_ReturnsEmptyList() {
        savePayment(
                new BigDecimal("120.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                "Ático Sol", "Lucía Gómez", "Tarjeta •••• 4444",
                firstBooking, firstProperty, LocalDateTime.of(2026, 12, 22, 11, 0)
        );

        entityManager.clear();

        List<Payment> result = paymentRepository.findByPropertyIdOrderByPaymentDateDesc(999999L);

        assertTrue(result.isEmpty());
    }
}
