package es.uclm.rental_platform.web;

import es.uclm.rental_platform.domain.Payment;
import es.uclm.rental_platform.domain.PaymentMethod;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.service.PaymentService;
import es.uclm.rental_platform.service.exception.InvalidPaymentDataException;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class PaymentController {

    private static final String ATTR_HOLDER_NAME = "holderName";

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping({"/pagos/nuevo", "/payments/new"})
    public String showPaymentForm(@RequestParam(required = false) Long bookingId,
                                  @RequestParam(required = false) Long propertyId,
                                  @RequestParam(required = false) BigDecimal amount,
                                  @RequestParam(required = false) String concept,
                                  HttpSession session,
                                  Model model) {

        PaymentService.PaymentFormData formData = paymentService.preparePaymentForm(
                bookingId, propertyId, amount, concept
        );

        User loggedUser = (User) session.getAttribute("loggedUser");
        if (!model.containsAttribute(ATTR_HOLDER_NAME) && loggedUser != null && loggedUser.getName() != null) {
            model.addAttribute(ATTR_HOLDER_NAME, loggedUser.getName());
        }

        model.addAttribute("booking", formData.booking());
        model.addAttribute("property", formData.property());
        model.addAttribute("bookingId", formData.bookingId());
        model.addAttribute("propertyId", formData.propertyId());
        model.addAttribute("amount", formData.amount());
        model.addAttribute("concept", formData.concept());
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("properties", formData.properties());

        return "payment/payment-form";
    }

    @PostMapping({"/pagos", "/payments"})
    public String processPayment(@RequestParam(required = false) Long bookingId,
                                 @RequestParam(required = false) Long propertyId,
                                 @RequestParam(required = false) BigDecimal amount,
                                 @RequestParam(required = false) String paymentMethod,
                                 @RequestParam(required = false) String concept,
                                 @RequestParam(required = false) String holderName,
                                 @RequestParam(required = false) String cardNumber,
                                 @RequestParam(required = false) String expiryDate,
                                 @RequestParam(required = false) String cvv,
                                 @RequestParam(required = false) String bizumPhone,
                                 @RequestParam(required = false) String paypalEmail,
                                 RedirectAttributes redirectAttributes) {
        try {
            Payment savedPayment = paymentService.processPayment(
                    bookingId, propertyId, amount, paymentMethod, concept,
                    holderName, cardNumber, expiryDate, cvv, bizumPhone, paypalEmail
            );
            redirectAttributes.addFlashAttribute(
                    "success",
                    "¡Pago #" + savedPayment.getId() + " por importe de " + savedPayment.getAmount() + " € procesado y completado con éxito!"
            );
            return "redirect:/pagos";
        } catch (InvalidPaymentDataException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            redirectAttributes.addFlashAttribute(ATTR_HOLDER_NAME, holderName);
            redirectAttributes.addFlashAttribute("selectedMethod", paymentMethod);
            return buildRetryRedirectUrl(bookingId, propertyId, amount);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo procesar el pago: " + e.getMessage());
            return buildRetryRedirectUrl(bookingId, propertyId, amount);
        }
    }

    @GetMapping({"/pagos", "/payments"})
    public String listPayments(Model model) {
        List<Payment> payments = paymentService.getAllPayments();
        model.addAttribute("payments", payments);
        return "payment/payment-list";
    }

    private String buildRetryRedirectUrl(Long bookingId, Long propertyId, BigDecimal amount) {
        StringBuilder url = new StringBuilder("redirect:/pagos/nuevo");
        boolean hasParam = false;
        if (bookingId != null) {
            url.append("?bookingId=").append(bookingId);
            hasParam = true;
        } else if (propertyId != null) {
            url.append("?propertyId=").append(propertyId);
            hasParam = true;
        }
        if (amount != null) {
            url.append(hasParam ? "&" : "?").append("amount=").append(amount);
        }
        return url.toString();
    }
}

