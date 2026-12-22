# Base Técnica y Configuración

Este documento detalla la base técnica del proyecto **AlohaRent** (`es.uclm.rental_platform`), las herramientas de construcción y la justificación de las dependencias y plugins configurados en `pom.xml`.

## Entorno de Construcción y Ejecución

- **Lenguaje:** Java 21
- **Herramienta de compilación:** Maven (a través de Maven Wrapper `mvnw` / `mvnw.cmd`)
- **Framework principal:** Spring Boot `3.3.4`

### Comandos de Construcción y Verificación

Para garantizar que el proyecto es reproducible y verificable en cualquier entorno local sin depender de configuraciones del IDE, se emplea el Maven Wrapper:

- **Limpiar artefactos generados:**
  ```bash
  # Windows PowerShell
  .\mvnw.cmd clean
  # Linux / macOS
  ./mvnw clean
  ```

- **Compilar y ejecutar pruebas:**
  ```bash
  # Windows PowerShell
  .\mvnw.cmd test
  # Linux / macOS
  ./mvnw test
  ```

- **Verificación completa e informes (Surefire + JaCoCo):**
  ```bash
  # Windows PowerShell
  .\mvnw.cmd clean verify
  # Linux / macOS
  ./mvnw clean verify
  ```

- **Análisis estático en SonarQube (requiere variable de entorno `SONAR_TOKEN`):**
  ```bash
  # Windows PowerShell
  .\mvnw.cmd clean verify sonar:sonar
  # Linux / macOS
  ./mvnw clean verify sonar:sonar
  ```

- **Arrancar la aplicación localmente:**
  ```bash
  # Windows PowerShell
  .\mvnw.cmd spring-boot:run
  # Linux / macOS
  ./mvnw spring-boot:run
  ```
  - Aplicación web: `http://localhost:8080/`
  - Consola H2: `http://localhost:8080/h2-console` (`jdbc:h2:mem:rentaldb`, usuario `sa`, contraseña vacía)

---

## Justificación de Dependencias y Plugins (`pom.xml`)

Cada dependencia y plugin incluido en `pom.xml` responde a una necesidad real del proyecto:

1. **`spring-boot-starter-web`**:
   - *Propósito:* Proporciona la infraestructura web basada en Spring MVC (`@Controller`, `@GetMapping`, `@PostMapping`) y el servidor embebido Tomcat para atender las peticiones HTTP.
2. **`spring-boot-starter-thymeleaf`**:
   - *Propósito:* Motor de plantillas HTML renderizadas en servidor (`src/main/resources/templates/`) que integra vistas y fragmentos reutilizables con el modelo de Spring MVC y protección CSRF automática en formularios.
3. **`spring-boot-starter-data-jpa` (`jpa`)**:
   - *Propósito:* Abstrae la capa de persistencia mediante JPA/Hibernate y repositorios Spring Data (`JpaRepository`), permitiendo consultas JPQL tipadas, transacciones declarativas (`@Transactional`) y portabilidad frente al motor de base de datos (ADR-002).
4. **`com.h2database:h2` (`h2`, ámbito `runtime`)**:
   - *Propósito:* Base de datos relacional embebida en memoria (`jdbc:h2:mem:rentaldb`) que ofrece arranque inmediato sin infraestructura externa, consola web de inspección (`/h2-console`) y aislamiento completo durante los tests (`create-drop`).
5. **`spring-boot-starter-security` (`security`)**:
   - *Propósito:* Protege las rutas privadas de la aplicación, habilita protección CSRF activa en formularios `POST`, gestiona el cierre de sesión y provee `BCryptPasswordEncoder` para almacenar contraseñas cifradas de forma segura.
6. **`spring-boot-starter-test` y `spring-security-test` (ámbito `test`)**:
   - *Propósito:* Integran JUnit 5, Mockito, MockMvc y utilidades de seguridad (`@WithMockUser`, `.with(csrf())`) para probar de forma aislada repositorios (`@DataJpaTest`), servicios y controladores (`@WebMvcTest` / `@SpringBootTest`).
7. **`jacoco-maven-plugin` (`0.8.14`, `jacoco`)**:
   - *Propósito:* Instrumenta la ejecución de los tests (`prepare-agent`) y genera automáticamente informes de cobertura de instrucciones, ramas y líneas en la fase `verify` (`target/site/jacoco/index.html` y `jacoco.xml`), con soporte para classfiles de JDK 21–25.
8. **`sonar-maven-plugin` (`4.0.0.4121`, `sonar`)**:
   - *Propósito:* Ejecuta el análisis estático de calidad contra el servidor SonarQube (`AlohaRent`), evaluando fiabilidad, seguridad, mantenibilidad, duplicaciones e importando la cobertura generada por JaCoCo (`jacoco.xml`).
