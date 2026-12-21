# Diagramas y Modelos del Sistema

Este directorio almacena los artefactos gráficos y modelos de partida y evolución del sistema:

- **Casos de Uso:** Modelo de casos de uso inicial del cliente y sus refinamientos.
- **Modelo de Dominio / Clases:** Diagrama estructural actualizado a partir de las entidades JPA y enumerados reales en `src/main/java`.
- **Diagramas de Secuencia o Componentes:** Trazabilidad de interacciones complejas.

> Todos los cambios en el modelo de dominio implementado en código deben verse reflejados en este documento.

---

## Modelo de Dominio / Diagrama de Clases (`src/main/java`)

Diagrama generado a partir de las entidades JPA en `es.uclm.rental_platform.persistence` (`User`) y `es.uclm.rental_platform.domain` (`Property`, `Booking`, `BookingStatus`, `Review`, `WishlistItem`, `Payment`, `PaymentMethod`, `PaymentStatus`):

```mermaid
classDiagram
    class User {
        <<Entity: users>>
        +Long id
        +String name
        +String email
        +String passwordHash
        +String role
        +Double reputationScore
        +Boolean verified
        +LocalDateTime createdAt
    }

    class Property {
        <<Entity: properties>>
        +Long id
        +String address
        +String title
        +String description
        +String city
        +String destination
        +String type
        +String propertyType
        +double pricePerNight
        +int capacity
        +boolean available
        +boolean directBooking
        +String imageUrl
        +Double rating
        +Integer reviewCount
    }

    class Booking {
        <<Entity: bookings>>
        +Long id
        +LocalDate checkIn
        +LocalDate checkOut
        +int guests
        +double totalPrice
        +BookingStatus status
        +LocalDateTime createdAt
    }

    class BookingStatus {
        <<enumeration>>
        PENDING
        CONFIRMED
        CANCELLED
        REJECTED
    }

    class Review {
        <<Entity: reviews>>
        +Long id
        +String authorName
        +double rating
        +String comment
        +LocalDateTime createdAt
    }

    class WishlistItem {
        <<Entity: wishlist_items>>
        +Long id
        +LocalDateTime createdAt
    }

    class Payment {
        <<Entity: payments>>
        +Long id
        +BigDecimal amount
        +PaymentMethod paymentMethod
        +PaymentStatus status
        +LocalDateTime paymentDate
        +String concept
        +String holderName
        +String paymentReference
    }

    class PaymentMethod {
        <<enumeration>>
        TARJETA
        BIZUM
        PAYPAL
        TRANSFERENCIA
    }

    class PaymentStatus {
        <<enumeration>>
        PENDIENTE
        COMPLETADO
        RECHAZADO
    }

    Booking "*" --> "1" Property : property (property_id)
    Booking "*" --> "1" User : tenant (tenant_id)
    Booking --> "1" BookingStatus : status

    Review "*" --> "1" Property : property (property_id)
    Review "*" --> "0..1" User : author (author_id)

    WishlistItem "*" --> "1" User : user (user_id)
    WishlistItem "*" --> "1" Property : property (property_id)

    Payment "*" --> "0..1" Booking : booking (booking_id)
    Payment "*" --> "0..1" Property : property (property_id)
    Payment --> "1" PaymentMethod : paymentMethod
    Payment --> "1" PaymentStatus : status
```

### Notas del modelo JPA

- Todas las asociaciones `@ManyToOne` utilizan `FetchType.LAZY` (ADR-002), empleando `@EntityGraph` o `LEFT JOIN FETCH` en repositorios cuando las vistas requieren datos relacionados.
- `User.email` cuenta con restricción de unicidad en tabla `users`.
- `WishlistItem` define una restricción única compuesta sobre `(user_id, property_id)` en `wishlist_items`.
- `Review.author` es opcional (`0..1`) para soportar reseñas anónimas o semilla junto con `authorName`.
- `Payment.booking` y `Payment.property` son opcionales (`0..1`) para permitir tanto pagos vinculados a una reserva o alojamiento como pagos directos desde la pasarela.
