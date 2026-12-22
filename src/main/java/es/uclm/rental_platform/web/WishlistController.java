package es.uclm.rental_platform.web;

import es.uclm.rental_platform.domain.WishlistItem;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.service.UserService;
import es.uclm.rental_platform.service.WishlistService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class WishlistController {

    private static final String REDIRECT_LOGIN = "redirect:/login";

    private final WishlistService wishlistService;
    private final UserService userService;

    public WishlistController(WishlistService wishlistService, UserService userService) {
        this.wishlistService = wishlistService;
        this.userService = userService;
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

    @GetMapping("/favoritos")
    public String showWishlist(HttpSession session, Model model) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            return REDIRECT_LOGIN;
        }

        List<WishlistItem> wishlistItems = wishlistService.getUserWishlist(user.getId());
        model.addAttribute("wishlistItems", wishlistItems);
        model.addAttribute("wishlistCount", wishlistItems.size());
        return "wishlist/my-wishlist";
    }

    @PostMapping("/favoritos/{propertyId}/toggle")
    public String toggleWishlist(@PathVariable Long propertyId,
                                 @RequestParam(required = false) String redirectTo,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            return REDIRECT_LOGIN;
        }

        try {
            boolean added = wishlistService.toggleWishlist(user.getId(), propertyId);
            String message = added
                    ? "Alojamiento guardado en tu lista de deseos."
                    : "Alojamiento eliminado de tu lista de deseos.";
            redirectAttributes.addFlashAttribute("wishlistSuccess", message);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("wishlistError", e.getMessage());
        }

        String safeTarget = resolveSafeRedirect(redirectTo, "/properties/" + propertyId);
        return "redirect:" + safeTarget;
    }

    @PostMapping("/favoritos/{propertyId}/eliminar")
    public String removeFromWishlist(@PathVariable Long propertyId,
                                     HttpSession session,
                                     RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            return REDIRECT_LOGIN;
        }

        try {
            wishlistService.removeFromWishlist(user.getId(), propertyId);
            redirectAttributes.addFlashAttribute("wishlistSuccess", "Alojamiento eliminado de tu lista de deseos.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("wishlistError", e.getMessage());
        }

        return "redirect:/favoritos";
    }

    private String resolveSafeRedirect(String redirectTo, String defaultTarget) {
        if (redirectTo != null && redirectTo.startsWith("/") && !redirectTo.startsWith("//")) {
            return redirectTo;
        }
        return defaultTarget;
    }
}
