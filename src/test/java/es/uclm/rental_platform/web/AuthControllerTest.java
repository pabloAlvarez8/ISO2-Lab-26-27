package es.uclm.rental_platform.web;

import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.persistence.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AuthControllerTest {

        private static final String NAME = "Pablo Alvarez";
        private static final String EMAIL = "pablo@gmail.com";
        private static final String PASSWORD = "Pablo123";

        @Autowired
        private WebApplicationContext context;

        @Autowired
        private UserRepository userRepository;

        private MockMvc mockMvc;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.webAppContextSetup(context)
                                .apply(springSecurity())
                                .build();
                userRepository.deleteAll();
        }

        private void registrarPablo() throws Exception {
                mockMvc.perform(post("/register")
                                .param("name", NAME)
                                .param("email", EMAIL)
                                .param("password", PASSWORD)
                                .param("role", "TENANT")
                                .with(csrf()))
                                .andExpect(status().is3xxRedirection());
        }

        private void assertLoginFallido(String email, String password) throws Exception {
                MockHttpSession session = new MockHttpSession();

                mockMvc.perform(post("/login")
                                .param("email", email)
                                .param("password", password)
                                .with(csrf())
                                .session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("login"))
                                .andExpect(content().string(containsString("Correo o contraseña incorrectos.")));

                assertNull(session.getAttribute("loggedUser"));
                assertNull(session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
        }

        // 1. Usuario y contraseña correctos
        @Test
        void login_ConUsuarioYContrasenaCorrectos_IniciaSesionYRedirige() throws Exception {
                registrarPablo();
                MockHttpSession session = new MockHttpSession();

                mockMvc.perform(post("/login")
                                .param("email", EMAIL)
                                .param("password", PASSWORD)
                                .with(csrf())
                                .session(session))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/"));

                User logged = (User) session.getAttribute("loggedUser");
                assertNotNull(logged);
                assertEquals(EMAIL, logged.getEmail());

                SecurityContext sec = (SecurityContext) session.getAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                assertNotNull(sec);
                assertNotNull(sec.getAuthentication());
        }

        // 2. Email correcto y contraseña incorrecta
        @Test
        void login_ConEmailCorrectoYContrasenaIncorrecta_MuestraError() throws Exception {
                registrarPablo();
                assertLoginFallido(EMAIL, "OtraClave99");
        }

        // 3. Email incorrecto y contraseña correcta
        @Test
        void login_ConEmailIncorrectoYContrasenaCorrecta_MuestraError() throws Exception {
                registrarPablo();
                assertLoginFallido("otro@gmail.com", PASSWORD);
        }

        // 4. Email y contraseña incorrectos
        @Test
        void login_ConEmailYContrasenaIncorrectos_MuestraError() throws Exception {
                registrarPablo();
                assertLoginFallido("noexiste@gmail.com", "MalPassword1");
        }

        // 5. Email sin arroba
        @Test
        void registro_ConEmailSinArroba_MuestraErrorYNoGuarda() throws Exception {
                MockHttpSession session = new MockHttpSession();

                mockMvc.perform(post("/register")
                                .param("name", NAME)
                                .param("email", "pablogmail.com")
                                .param("password", PASSWORD)
                                .param("role", "TENANT")
                                .with(csrf())
                                .session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("register"))
                                .andExpect(content().string(
                                                containsString("El formato del correo electrónico no es válido.")));

                assertEquals(0, userRepository.count());
                assertNull(session.getAttribute("loggedUser"));
        }

        // 6. Contraseña con menos de 8 caracteres
        @Test
        void registro_ConContrasenaMenorDe8Caracteres_MuestraErrorYNoGuarda() throws Exception {
                MockHttpSession session = new MockHttpSession();

                mockMvc.perform(post("/register")
                                .param("name", NAME)
                                .param("email", EMAIL)
                                .param("password", "Pablo12")
                                .param("role", "TENANT")
                                .with(csrf())
                                .session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("register"))
                                .andExpect(content().string(
                                                containsString("La contraseña debe tener al menos 8 caracteres.")));

                assertTrue(userRepository.findByEmail(EMAIL).isEmpty());
                assertNull(session.getAttribute("loggedUser"));
        }

        // 7. Usuario duplicado
        @Test
        void registro_ConUsuarioDuplicado_MuestraError() throws Exception {
                registrarPablo();

                mockMvc.perform(post("/register")
                                .param("name", NAME)
                                .param("email", EMAIL)
                                .param("password", PASSWORD)
                                .param("role", "TENANT")
                                .with(csrf()))
                                .andExpect(status().isOk())
                                .andExpect(view().name("register"))
                                .andExpect(content()
                                                .string(containsString("El correo electrónico ya está registrado.")));

                assertEquals(1, userRepository.count());
        }

        // 8. No poner nada en los campos (vacíos)
        @Test
        void login_ConCamposVacios_MuestraError() throws Exception {
                assertLoginFallido("", "");
        }

        // 9. Poner un emoji en el usuario
        @Test
        void login_ConEmoji_NoFallaLaAppYMuestraError() throws Exception {
                registrarPablo();
                assertLoginFallido(EMAIL, "🔒Pablo123");
        }

}