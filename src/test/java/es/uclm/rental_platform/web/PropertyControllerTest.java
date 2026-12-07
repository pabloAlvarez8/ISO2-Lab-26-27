package es.uclm.rental_platform.web;

import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.domain.Review;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.repository.PropertyRepository;
import es.uclm.rental_platform.security.SecurityConfig;
import es.uclm.rental_platform.service.PropertyService;
import es.uclm.rental_platform.service.ReviewService;
import es.uclm.rental_platform.service.WishlistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PropertyController.class)
@Import(SecurityConfig.class)
class PropertyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PropertyService propertyService;

    @MockBean
    private PropertyRepository propertyRepository;

    @MockBean
    private ReviewService reviewService;

    @MockBean
    private WishlistService wishlistService;

    @Test
    void showRegistrationForm_WhenAnonymous_RedirectsToLogin() throws Exception {
        mockMvc.perform(get("/inmuebles/alta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));
    }

    @Test
    @WithMockUser
    void showRegistrationForm_WhenTenantRole_RedirectsToLogin() throws Exception {
        User tenant = new User("Ana", "ana@example.com", "hash", "TENANT");
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", tenant);

        mockMvc.perform(get("/inmuebles/alta").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser
    void showRegistrationForm_WhenLandlordRole_ReturnsPropertiesView() throws Exception {
        User landlord = new User("Carlos", "carlos@example.com", "hash", "LANDLORD");
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", landlord);

        mockMvc.perform(get("/inmuebles/alta").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("properties"));
    }

    @Test
    @WithMockUser
    void registerProperty_WhenValidWithCsrf_RedirectsWithSuccessFlash() throws Exception {
        User landlord = new User("Carlos", "carlos@example.com", "hash", "LANDLORD");
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", landlord);

        Property saved = new Property("Calle Sol 10", 95.0, "Apartamento", "Madrid", 4, true);
        when(propertyService.registerProperty(any(Property.class))).thenReturn(saved);

        mockMvc.perform(post("/inmuebles/alta")
                        .session(session)
                        .with(csrf())
                        .param("address", "Calle Sol 10")
                        .param("pricePerNight", "95.0")
                        .param("type", "Apartamento")
                        .param("destination", "Madrid")
                        .param("capacity", "4")
                        .param("directBooking", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inmuebles/alta"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    @WithMockUser
    void registerProperty_WhenServiceThrows_RedirectsWithErrorFlash() throws Exception {
        User landlord = new User("Carlos", "carlos@example.com", "hash", "LANDLORD");
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", landlord);

        when(propertyService.registerProperty(any(Property.class)))
                .thenThrow(new IllegalStateException("Ya existe un inmueble registrado con esa misma dirección."));

        mockMvc.perform(post("/inmuebles/alta")
                        .session(session)
                        .with(csrf())
                        .param("address", "Calle Sol 10")
                        .param("pricePerNight", "95.0")
                        .param("type", "Apartamento")
                        .param("destination", "Madrid")
                        .param("capacity", "4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inmuebles/alta"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void showPropertyDetail_WhenPropertyExists_ReturnsDetailViewWithReviews() throws Exception {
        Property property = new Property("Loft Centro", 110.0, "Loft", "Madrid", 2, true);
        property.setId(1L);
        Review review = new Review(property, null, "Lucía", 4.5, "Muy acogedor");

        when(propertyRepository.findById(1L)).thenReturn(Optional.of(property));
        when(reviewService.getReviewsByProperty(1L)).thenReturn(List.of(review));
        when(reviewService.countReviewsByProperty(1L)).thenReturn(1L);

        mockMvc.perform(get("/properties/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("property-detail"))
                .andExpect(model().attribute("property", property))
                .andExpect(model().attribute("reviewCount", 1L))
                .andExpect(model().attributeExists("reviews"));
    }

    @Test
    void showPropertyDetail_WhenPropertyNotFound_RedirectsHomeWithError() throws Exception {
        when(propertyRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/properties/99"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void addReview_WhenValidWithCsrf_RedirectsToReviewsWithSuccess() throws Exception {
        Property property = new Property("Loft Centro", 110.0, "Loft", "Madrid", 2, true);
        Review review = new Review(property, null, "Lucía", 5.0, "Excelente estancia");
        when(reviewService.addReview(eq(1L), isNull(), eq("Lucía"), eq(5.0), eq("Excelente estancia")))
                .thenReturn(review);

        mockMvc.perform(post("/properties/1/reviews")
                        .with(csrf())
                        .param("rating", "5.0")
                        .param("comment", "Excelente estancia")
                        .param("authorName", "Lucía"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/properties/1#reviews"))
                .andExpect(flash().attributeExists("reviewSuccess"));
    }

    @Test
    void addReview_WhenServiceThrows_RedirectsToReviewsWithError() throws Exception {
        when(reviewService.addReview(eq(1L), any(), any(), eq(6.0), any()))
                .thenThrow(new IllegalArgumentException("La puntuación debe estar comprendida entre 0.5 y 5.0 estrellas."));

        mockMvc.perform(post("/properties/1/reviews")
                        .with(csrf())
                        .param("rating", "6.0")
                        .param("comment", "Fuera de rango"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/properties/1#reviews"))
                .andExpect(flash().attributeExists("reviewError"));
    }
}
