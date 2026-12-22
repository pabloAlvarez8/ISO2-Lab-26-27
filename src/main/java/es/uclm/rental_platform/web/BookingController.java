package es.uclm.rental_platform.web;

import es.uclm.rental_platform.domain.Booking;
import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.service.BookingService;
import es.uclm.rental_platform.service.PaymentService;
import es.uclm.rental_platform.service.PropertyService;
import es.uclm.rental_platform.service.UserService;
import es.uclm.rental_platform.service.exception.BookingOverlapException;
import es.uclm.rental_platform.service.exception.ExceededCapacityException;
import es.uclm.rental_platform.service.exception.InvalidBookingDatesException;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
public class BookingController {

    private static final String REDIRECT_LOGIN = "redirect:/login";
    private static final String ERROR_ATTR = "error";

    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final PropertyService propertyService;
    private final UserService userService;
    private final es.uclm.rental_platform.service.ReviewService reviewService;

    public BookingController(BookingService bookingService,
                             PaymentService paymentService,
                             PropertyService propertyService,
                             UserService userService,
                             es.uclm.rental_platform.service.ReviewService reviewService) {
        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.propertyService = propertyService;
        this.userService = userService;
        this.reviewService = reviewService;
    }

    private User getAuthenticatedUser(HttpSession session) {
        User loggedUser = (User) session.getAttribute("loggedUser");
        if (loggedUser != null) {
            return loggedUser;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            return userService.findByEmail(auth.getName()).orElse(null);
        }
        return null;
    }

    @GetMapping("/properties/{propertyId}/book")
    public String showBookingForm(@PathVariable Long propertyId,
                                  HttpSession session,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            return REDIRECT_LOGIN;
        }

        Property property = propertyService.findById(propertyId).orElse(null);
        if (property == null) {
            redirectAttributes.addFlashAttribute(ERROR_ATTR, "El alojamiento seleccionado no existe.");
            return "redirect:/";
        }

        model.addAttribute("property", property);
        model.addAttribute("reviews", reviewService.getReviewsByProperty(propertyId));
        model.addAttribute("reviewCount", reviewService.countReviewsByProperty(propertyId));
        model.addAttribute("defaultCheckIn", LocalDate.now().plusDays(1));
        model.addAttribute("defaultCheckOut", LocalDate.now().plusDays(4));
        model.addAttribute("defaultGuests", 2);

        return "booking/book-property";
    }

    @PostMapping("/properties/{propertyId}/book")
    public String processBooking(@PathVariable Long propertyId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
                                 @RequestParam(defaultValue = "1") int guests,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            return REDIRECT_LOGIN;
        }

        try {
            bookingService.createBooking(propertyId, user.getId(), checkIn, checkOut, guests);
            redirectAttributes.addFlashAttribute("success", "¡Tu reserva ha sido registrada correctamente!");
            return "redirect:/my-bookings";
        } catch (InvalidBookingDatesException | ExceededCapacityException | BookingOverlapException e) {
            redirectAttributes.addFlashAttribute(ERROR_ATTR, e.getMessage());
            return "redirect:/properties/" + propertyId + "/book";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(ERROR_ATTR, "Error inesperado al procesar la reserva: " + e.getMessage());
            return "redirect:/properties/" + propertyId + "/book";
        }
    }

    @GetMapping("/my-bookings")
    public String showMyBookings(HttpSession session, Model model) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            return REDIRECT_LOGIN;
        }

        List<Booking> bookings = bookingService.getBookingsByTenant(user.getId());
        List<Long> bookingIds = bookings.stream().map(Booking::getId).toList();
        model.addAttribute("bookings", bookings);
        model.addAttribute("paidBookingIds", paymentService.getPaidBookingIds(bookingIds));
        return "booking/my-bookings";
    }

    @PostMapping("/bookings/{bookingId}/cancel")
    public String cancelBooking(@PathVariable Long bookingId,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            return REDIRECT_LOGIN;
        }

        try {
            bookingService.cancelBooking(bookingId, user.getId());
            redirectAttributes.addFlashAttribute("success", "La reserva ha sido cancelada correctamente.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(ERROR_ATTR, e.getMessage());
        }
        return "redirect:/my-bookings";
    }
}
