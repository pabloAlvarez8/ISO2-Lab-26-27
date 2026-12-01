package es.uclm.rental_platform.web;

import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.domain.WishlistItem;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.persistence.UserRepository;
import es.uclm.rental_platform.security.SecurityConfig;
import es.uclm.rental_platform.service.WishlistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WishlistController.class)
@Import(SecurityConfig.class)
class WishlistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WishlistService wishlistService;

    @MockBean
    private UserRepository userRepository;

    private User loggedUser;
    private MockHttpSession session;
    private Property property;

    @BeforeEach
    void setUp() {
        loggedUser = new User("Elena Torres", "elena@example.com", "hashedPass", "TENANT");
        loggedUser.setId(1L);

        session = new MockHttpSession();
        session.setAttribute("loggedUser", loggedUser);

        property = new Property("Ático Sol", 130.0, "Apartamento", "Madrid", 4, true);
        property.setId(10L);
    }

    @Test
    void showWishlist_WhenAnonymous_RedirectsToLogin() throws Exception {
        mockMvc.perform(get("/favoritos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));
    }

    @Test
    @WithMockUser
    void showWishlist_WhenAuthenticated_ReturnsWishlistViewWithItems() throws Exception {
        WishlistItem item = new WishlistItem(loggedUser, property);
        when(wishlistService.getUserWishlist(1L)).thenReturn(List.of(item));

        mockMvc.perform(get("/favoritos").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("wishlist/my-wishlist"))
                .andExpect(model().attribute("wishlistCount", 1))
                .andExpect(content().string(containsString("Ático Sol")));
    }

    @Test
    @WithMockUser
    void toggleWishlist_WhenAddedWithCsrf_RedirectsToPropertyWithSuccess() throws Exception {
        when(wishlistService.toggleWishlist(1L, 10L)).thenReturn(true);

        mockMvc.perform(post("/favoritos/10/toggle")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/properties/10"))
                .andExpect(flash().attributeExists("wishlistSuccess"));
    }

    @Test
    @WithMockUser
    void toggleWishlist_WhenRemovedWithSafeRedirect_RedirectsToTarget() throws Exception {
        when(wishlistService.toggleWishlist(1L, 10L)).thenReturn(false);

        mockMvc.perform(post("/favoritos/10/toggle")
                        .session(session)
                        .with(csrf())
                        .param("redirectTo", "/favoritos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/favoritos"))
                .andExpect(flash().attributeExists("wishlistSuccess"));
    }

    @Test
    @WithMockUser
    void toggleWishlist_WhenExternalRedirectAttempt_FallsBackToPropertyDetail() throws Exception {
        when(wishlistService.toggleWishlist(1L, 10L)).thenReturn(true);

        mockMvc.perform(post("/favoritos/10/toggle")
                        .session(session)
                        .with(csrf())
                        .param("redirectTo", "https://evil.example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/properties/10"));
    }

    @Test
    @WithMockUser
    void toggleWishlist_WhenServiceThrows_RedirectsWithErrorFlash() throws Exception {
        when(wishlistService.toggleWishlist(1L, 99L))
                .thenThrow(new IllegalArgumentException("Alojamiento no encontrado con id: 99"));

        mockMvc.perform(post("/favoritos/99/toggle")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/properties/99"))
                .andExpect(flash().attributeExists("wishlistError"));
    }

    @Test
    @WithMockUser
    void removeFromWishlist_WhenAuthenticatedWithCsrf_RedirectsToFavoritosWithSuccess() throws Exception {
        mockMvc.perform(post("/favoritos/10/eliminar")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/favoritos"))
                .andExpect(flash().attributeExists("wishlistSuccess"));

        verify(wishlistService).removeFromWishlist(1L, 10L);
    }
}
