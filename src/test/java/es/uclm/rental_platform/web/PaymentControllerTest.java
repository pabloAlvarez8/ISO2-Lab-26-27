package es.uclm.rental_platform.web;

import es.uclm.rental_platform.domain.Booking;
import es.uclm.rental_platform.domain.BookingStatus;
import es.uclm.rental_platform.domain.Payment;
import es.uclm.rental_platform.domain.PaymentMethod;
import es.uclm.rental_platform.domain.PaymentStatus;
import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.security.SecurityConfig;
import es.uclm.rental_platform.service.PaymentService;
import es.uclm.rental_platform.service.PaymentService.PaymentFormData;
import es.uclm.rental_platform.service.exception.InvalidPaymentDataException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(PaymentController.class)
@Import(SecurityConfig.class)
class PaymentControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockBean
        private PaymentService paymentService;

        private Property property;
        private Booking booking;
        private User loggedUser;
        private PaymentFormData defaultFormData;

        @BeforeEach
        void setUp() {
                loggedUser = new User("Lucía Gómez", "lucia@example.com", "hashedPass", "TENANT");
                loggedUser.setId(1L);

                property = new Property("Ático Sol", 120.0, "Ático", "Madrid", 4, true);
                property.setId(10L);

                booking = new Booking(
                                property, loggedUser,
                                LocalDate.now().plusDays(2), LocalDate.now().plusDays(5),
                                2, 360.0, BookingStatus.PENDING);
                booking.setId(20L);

                defaultFormData = new PaymentFormData(
                                null, null, null, null,
                                new BigDecimal("180.00"),
                                "Reserva de alojamiento en AlohaRent",
                                List.of(property));
                when(paymentService.preparePaymentForm(any(), any(), any(), any())).thenReturn(defaultFormData);
        }

        @ParameterizedTest
        @ValueSource(strings = {"/pagos/nuevo", "/payments/new", "/pagos", "/payments"})
        void paymentGetEndpoints_WhenAnonymous_RedirectToLogin(String path) throws Exception {
                mockMvc.perform(get(path))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("http://localhost/login"));

                verifyNoInteractions(paymentService);
        }

        @Test
        void processPayment_WhenAnonymousWithCsrf_RedirectsToLoginAndDoesNotCallService() throws Exception {
                mockMvc.perform(post("/pagos")
                                .with(csrf())
                                .param("amount", "120.00")
                                .param("paymentMethod", "TRANSFERENCIA")
                                .param("holderName", "Lucía Gómez"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("http://localhost/login"));

                verifyNoInteractions(paymentService);
        }

        @Test
        @WithMockUser
        void showPaymentForm_WhenNoParams_ReturnsFormWithDefaults() throws Exception {
                mockMvc.perform(get("/pagos/nuevo"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("payment/payment-form"))
                                .andExpect(model().attribute("amount", new BigDecimal("180.00")))
                                .andExpect(model().attribute("concept", "Reserva de alojamiento en AlohaRent"))
                                .andExpect(model().attribute("paymentMethods", PaymentMethod.values()))
                                .andExpect(model().attribute("properties", List.of(property)));

                verify(paymentService).preparePaymentForm(null, null, null, null);
        }

        @Test
        @WithMockUser
        void showPaymentForm_WhenCustomAmountAndConceptWithoutIds_KeepsCustomValues() throws Exception {
                PaymentFormData customFormData = new PaymentFormData(
                                null, null, null, null,
                                new BigDecimal("210.00"), "Fianza estancia", List.of(property));
                when(paymentService.preparePaymentForm(null, null, new BigDecimal("210.00"), "Fianza estancia"))
                                .thenReturn(customFormData);

                mockMvc.perform(get("/pagos/nuevo")
                                .param("amount", "210.00")
                                .param("concept", "Fianza estancia"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("payment/payment-form"))
                                .andExpect(model().attribute("amount", new BigDecimal("210.00")))
                                .andExpect(model().attribute("concept", "Fianza estancia"));

                verify(paymentService).preparePaymentForm(null, null, new BigDecimal("210.00"), "Fianza estancia");
        }

        @Test
        @WithMockUser
        void showPaymentForm_WhenLoggedUserPresent_PrefillsHolderName() throws Exception {
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("loggedUser", loggedUser);

                mockMvc.perform(get("/pagos/nuevo").session(session))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("holderName", "Lucía Gómez"));
        }

        @Test
        @WithMockUser
        void showPaymentForm_WhenHolderNameAlreadyInFlash_KeepsFlashHolderName() throws Exception {
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("loggedUser", loggedUser);

                mockMvc.perform(get("/pagos/nuevo")
                                .session(session)
                                .flashAttr("holderName", "Titular Previo"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("holderName", "Titular Previo"));
        }

        @Test
        @WithMockUser
        void showPaymentForm_WhenLoggedUserHasNullName_DoesNotPrefillHolderName() throws Exception {
                User userWithoutName = new User(null, "noname@example.com", "hashedPass", "TENANT");
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("loggedUser", userWithoutName);

                mockMvc.perform(get("/pagos/nuevo").session(session))
                                .andExpect(status().isOk())
                                .andExpect(model().attributeDoesNotExist("holderName"));
        }

        @Test
        @WithMockUser
        void showPaymentForm_WhenBookingExists_UsesBookingAmountAndConcept() throws Exception {
                PaymentFormData bookingFormData = new PaymentFormData(
                                booking, property, 20L, 10L,
                                new BigDecimal("360.00"), "Reserva #20 - Ático Sol", List.of(property));
                when(paymentService.preparePaymentForm(20L, null, null, null)).thenReturn(bookingFormData);

                mockMvc.perform(get("/pagos/nuevo").param("bookingId", "20"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("booking", booking))
                                .andExpect(model().attribute("property", property))
                                .andExpect(model().attribute("bookingId", 20L))
                                .andExpect(model().attribute("propertyId", 10L))
                                .andExpect(model().attribute("amount", new BigDecimal("360.00")))
                                .andExpect(model().attribute("concept", "Reserva #20 - Ático Sol"));

                verify(paymentService).preparePaymentForm(20L, null, null, null);
        }

        @Test
        @WithMockUser
        void showPaymentForm_WhenPropertyExists_UsesPropertyPriceAndConcept() throws Exception {
                PaymentFormData propertyFormData = new PaymentFormData(
                                null, property, null, 10L,
                                new BigDecimal("120.00"), "Estancia en Ático Sol", List.of(property));
                when(paymentService.preparePaymentForm(null, 10L, null, null)).thenReturn(propertyFormData);

                mockMvc.perform(get("/pagos/nuevo").param("propertyId", "10"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("property", property))
                                .andExpect(model().attribute("propertyId", 10L))
                                .andExpect(model().attribute("amount", new BigDecimal("120.00")))
                                .andExpect(model().attribute("concept", "Estancia en Ático Sol"));

                verify(paymentService).preparePaymentForm(null, 10L, null, null);
        }

        @Test
        @WithMockUser
        void showPaymentForm_WhenEnglishRoute_ReturnsFormView() throws Exception {
                mockMvc.perform(get("/payments/new"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("payment/payment-form"));
        }

        @Test
        @WithMockUser
        void processPayment_WhenValid_CallsServiceAndRedirectsWithExactSuccessMessage() throws Exception {
                Payment saved = new Payment(
                                new BigDecimal("180.00"), PaymentMethod.TRANSFERENCIA, PaymentStatus.COMPLETADO,
                                "Reserva", "Lucía Gómez", "Transferencia verificada", booking, property);
                saved.setId(7L);
                when(paymentService.processPayment(
                                20L, null, new BigDecimal("180.00"), "TRANSFERENCIA", "Reserva",
                                "Lucía Gómez", null, null, null, null, null)).thenReturn(saved);

                mockMvc.perform(post("/pagos")
                                .with(csrf())
                                .param("bookingId", "20")
                                .param("amount", "180.00")
                                .param("paymentMethod", "TRANSFERENCIA")
                                .param("concept", "Reserva")
                                .param("holderName", "Lucía Gómez"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/pagos"))
                                .andExpect(flash().attribute(
                                                "success",
                                                "¡Pago #7 por importe de 180.00 € procesado y completado con éxito!"));

                verify(paymentService).processPayment(
                                20L, null, new BigDecimal("180.00"), "TRANSFERENCIA", "Reserva",
                                "Lucía Gómez", null, null, null, null, null);
        }

        @Test
        @WithMockUser
        void processPayment_WhenInvalidWithBookingId_RedirectsToRetryUrlAndPreservesInput() throws Exception {
                when(paymentService.processPayment(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                                any()))
                                .thenThrow(new InvalidPaymentDataException("Datos inválidos"));

                mockMvc.perform(post("/pagos")
                                .with(csrf())
                                .param("bookingId", "20")
                                .param("amount", "360.00")
                                .param("paymentMethod", "TARJETA")
                                .param("holderName", "Lucía Gómez"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/pagos/nuevo?bookingId=20&amount=360.00"))
                                .andExpect(flash().attribute("error", "Datos inválidos"))
                                .andExpect(flash().attribute("holderName", "Lucía Gómez"))
                                .andExpect(flash().attribute("selectedMethod", "TARJETA"));

                verify(paymentService).processPayment(
                                20L, null, new BigDecimal("360.00"), "TARJETA", null,
                                "Lucía Gómez", null, null, null, null, null);
        }

        @Test
        @WithMockUser
        void processPayment_WhenInvalidWithPropertyId_RedirectsToRetryUrlAndPreservesInput() throws Exception {
                when(paymentService.processPayment(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                                any()))
                                .thenThrow(new InvalidPaymentDataException("Teléfono inválido"));

                mockMvc.perform(post("/pagos")
                                .with(csrf())
                                .param("propertyId", "10")
                                .param("amount", "120.00")
                                .param("paymentMethod", "BIZUM")
                                .param("holderName", "Lucía Gómez"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/pagos/nuevo?propertyId=10&amount=120.00"))
                                .andExpect(flash().attribute("error", "Teléfono inválido"))
                                .andExpect(flash().attribute("holderName", "Lucía Gómez"))
                                .andExpect(flash().attribute("selectedMethod", "BIZUM"));
        }

        @Test
        @WithMockUser
        void processPayment_WhenInvalidWithoutIdsAndWithAmount_RedirectsWithAmountOnly() throws Exception {
                when(paymentService.processPayment(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                                any()))
                                .thenThrow(new InvalidPaymentDataException("Email inválido"));

                mockMvc.perform(post("/pagos")
                                .with(csrf())
                                .param("amount", "50.00")
                                .param("paymentMethod", "PAYPAL")
                                .param("holderName", "Lucía Gómez"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/pagos/nuevo?amount=50.00"))
                                .andExpect(flash().attribute("error", "Email inválido"))
                                .andExpect(flash().attribute("holderName", "Lucía Gómez"))
                                .andExpect(flash().attribute("selectedMethod", "PAYPAL"));
        }

        @Test
        @WithMockUser
        void processPayment_WhenInvalidWithoutIdsOrAmount_RedirectsToBaseFormUrl() throws Exception {
                when(paymentService.processPayment(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                                any()))
                                .thenThrow(new InvalidPaymentDataException("Importe obligatorio"));

                mockMvc.perform(post("/pagos")
                                .with(csrf())
                                .param("paymentMethod", "TRANSFERENCIA")
                                .param("holderName", "Lucía Gómez"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/pagos/nuevo"))
                                .andExpect(flash().attribute("error", "Importe obligatorio"));
        }

        @Test
        @WithMockUser
        void processPayment_WhenUnexpectedError_RedirectsToRetryUrlWithErrorFlash() throws Exception {
                when(paymentService.processPayment(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                                any()))
                                .thenThrow(new RuntimeException("Fallo interno"));

                mockMvc.perform(post("/payments")
                                .with(csrf())
                                .param("propertyId", "10")
                                .param("amount", "120.00"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/pagos/nuevo?propertyId=10&amount=120.00"))
                                .andExpect(flash().attribute("error", "No se pudo procesar el pago: Fallo interno"));
        }

        @Test
        @WithMockUser
        void processPayment_WhenWithoutCsrf_ReturnsForbiddenAndDoesNotCallService() throws Exception {
                mockMvc.perform(post("/pagos")
                                .param("amount", "120.00")
                                .param("paymentMethod", "TRANSFERENCIA")
                                .param("holderName", "Lucía Gómez"))
                                .andExpect(status().isForbidden());

                verifyNoInteractions(paymentService);
        }

        @Test
        @WithMockUser
        void listPayments_ReturnsPaymentListViewWithRenderedDetails() throws Exception {
                Payment payment = new Payment(
                                new BigDecimal("180.00"), PaymentMethod.TARJETA, PaymentStatus.COMPLETADO,
                                "Estancia en Madrid", "Lucía Gómez", "Tarjeta •••• 5678", booking, property);
                payment.setId(1L);
                payment.setPaymentDate(LocalDateTime.of(2026, 12, 22, 10, 30));
                when(paymentService.getAllPayments()).thenReturn(List.of(payment));

                mockMvc.perform(get("/pagos"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("payment/payment-list"))
                                .andExpect(model().attribute("payments", List.of(payment)))
                                .andExpect(content().string(containsString("Estancia en Madrid")))
                                .andExpect(content().string(containsString("Lucía Gómez")))
                                .andExpect(content().string(containsString("Tarjeta •••• 5678")))
                                .andExpect(content().string(containsString("180.00 €")))
                                .andExpect(content().string(containsString("COMPLETADO")));

                verify(paymentService).getAllPayments();
        }

        @Test
        @WithMockUser
        void listPayments_WhenEnglishRouteAndEmpty_ShowsEmptyState() throws Exception {
                when(paymentService.getAllPayments()).thenReturn(List.of());

                mockMvc.perform(get("/payments"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("payment/payment-list"))
                                .andExpect(model().attribute("payments", List.of()))
                                .andExpect(content().string(containsString("Todavía no hay pagos registrados")));

                verify(paymentService).getAllPayments();
        }
}
