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
                                2, 360.0, BookingStatus.CONFIRMED);
                entityManager.persistAndFlush(firstBooking);

                secondBooking = new Booking(
                                secondProperty, tenant,
                                LocalDate.now().plusDays(10), LocalDate.now().plusDays(12),
                                2, 190.0, BookingStatus.PENDING);
                entityManager.persistAndFlush(secondBooking);
        }

        private Payment savePayment(BigDecimal amount,
                        PaymentMethod method,
                        PaymentStatus status,
                        String concept,
                        Booking booking,
                        Property property,
                        LocalDateTime paymentDate) {
                Payment payment = new Payment(amount, method, status, concept, "Lucía Gómez", "REF-1", booking,
                                property);
                payment.setPaymentDate(paymentDate);
                return entityManager.persistAndFlush(payment);
        }

        @Test
        void findAllWithDetailsOrderByPaymentDateDesc_ReturnsNewestFirstWithDetails() {
                savePayment(
                                new BigDecimal("120.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                                "Pago antiguo", firstBooking, firstProperty, LocalDateTime.now().minusDays(2));
                savePayment(
                                new BigDecimal("190.00"), PaymentMethod.BIZUM, PaymentStatus.PENDIENTE,
                                "Pago reciente", null, null, LocalDateTime.now().minusMinutes(5));

                List<Payment> result = paymentRepository.findAllWithDetailsOrderByPaymentDateDesc();

                assertEquals(2, result.size());
                assertEquals("Pago reciente", result.get(0).getConcept());
                assertNull(result.get(0).getBooking());
                assertNull(result.get(0).getProperty());
                assertEquals("Pago antiguo", result.get(1).getConcept());
                assertEquals(firstBooking.getId(), result.get(1).getBooking().getId());
                assertEquals(firstProperty.getId(), result.get(1).getProperty().getId());
        }

        @Test
        void findAllByOrderByPaymentDateDesc_ReturnsNewestFirst() {
                savePayment(
                                new BigDecimal("100.00"), PaymentMethod.PAYPAL, PaymentStatus.COMPLETADO,
                                "Primero", firstBooking, firstProperty, LocalDateTime.now().minusDays(3));
                savePayment(
                                new BigDecimal("200.00"), PaymentMethod.TRANSFERENCIA, PaymentStatus.COMPLETADO,
                                "Segundo", secondBooking, secondProperty, LocalDateTime.now().minusHours(1));

                List<Payment> result = paymentRepository.findAllByOrderByPaymentDateDesc();

                assertEquals(2, result.size());
                assertEquals("Segundo", result.get(0).getConcept());
                assertEquals("Primero", result.get(1).getConcept());
        }

        @Test
        void findByStatusOrderByPaymentDateDesc_FiltersByStatusAndOrdersDesc() {
                savePayment(
                                new BigDecimal("100.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                                "Completado antiguo", firstBooking, firstProperty, LocalDateTime.now().minusDays(2));
                savePayment(
                                new BigDecimal("150.00"), PaymentMethod.BIZUM, PaymentStatus.COMPLETADO,
                                "Completado reciente", secondBooking, secondProperty,
                                LocalDateTime.now().minusMinutes(10));
                savePayment(
                                new BigDecimal("200.00"), PaymentMethod.TRANSFERENCIA, PaymentStatus.RECHAZADO,
                                "Rechazado", firstBooking, firstProperty, LocalDateTime.now());

                List<Payment> result = paymentRepository.findByStatusOrderByPaymentDateDesc(PaymentStatus.COMPLETADO);

                assertEquals(2, result.size());
                assertEquals("Completado reciente", result.get(0).getConcept());
                assertEquals("Completado antiguo", result.get(1).getConcept());
        }

        @Test
        void findByBookingIdOrderByPaymentDateDesc_FiltersByBookingAndOrdersDesc() {
                savePayment(
                                new BigDecimal("100.00"), PaymentMethod.TARJETA, PaymentStatus.PENDIENTE,
                                "Reserva 1 intento 1", firstBooking, firstProperty, LocalDateTime.now().minusHours(5));
                savePayment(
                                new BigDecimal("360.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                                "Reserva 1 intento 2", firstBooking, firstProperty,
                                LocalDateTime.now().minusMinutes(5));
                savePayment(
                                new BigDecimal("190.00"), PaymentMethod.PAYPAL, PaymentStatus.COMPLETADO,
                                "Reserva 2", secondBooking, secondProperty, LocalDateTime.now());

                List<Payment> result = paymentRepository.findByBookingIdOrderByPaymentDateDesc(firstBooking.getId());

                assertEquals(2, result.size());
                assertEquals("Reserva 1 intento 2", result.get(0).getConcept());
                assertEquals("Reserva 1 intento 1", result.get(1).getConcept());
        }

        @Test
        void findByPropertyIdOrderByPaymentDateDesc_FiltersByPropertyAndOrdersDesc() {
                savePayment(
                                new BigDecimal("95.00"), PaymentMethod.BIZUM, PaymentStatus.COMPLETADO,
                                "Casa Mar antiguo", secondBooking, secondProperty, LocalDateTime.now().minusDays(1));
                savePayment(
                                new BigDecimal("190.00"), PaymentMethod.TRANSFERENCIA, PaymentStatus.COMPLETADO,
                                "Casa Mar reciente", secondBooking, secondProperty,
                                LocalDateTime.now().minusMinutes(1));
                savePayment(
                                new BigDecimal("120.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                                "Ático Sol", firstBooking, firstProperty, LocalDateTime.now());

                List<Payment> result = paymentRepository.findByPropertyIdOrderByPaymentDateDesc(secondProperty.getId());

                assertEquals(2, result.size());
                assertEquals("Casa Mar reciente", result.get(0).getConcept());
                assertEquals("Casa Mar antiguo", result.get(1).getConcept());
        }
}
