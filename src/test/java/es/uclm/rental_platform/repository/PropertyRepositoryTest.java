package es.uclm.rental_platform.repository;

import es.uclm.rental_platform.domain.Booking;
import es.uclm.rental_platform.domain.BookingStatus;
import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.persistence.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class PropertyRepositoryTest {

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Property madridApartment;
    private Property toledoHouse;
    private Property unavailableProperty;
    private User tenant;

    @BeforeEach
    void setUp() {
        tenant = new User("Ana Viajera", "ana.viajera@example.com", "hashedPassword", "TENANT");
        entityManager.persistAndFlush(tenant);

        madridApartment = new Property(
                "Apartamento Centro Madrid",
                "Luminoso apartamento en el centro",
                "Madrid",
                "Apartamento",
                120.0,
                4,
                true,
                null,
                4.5,
                10
        );
        entityManager.persistAndFlush(madridApartment);

        toledoHouse = new Property(
                "Casa Rural Toledo",
                "Casa tranquila con jardín",
                "Toledo",
                "Casa",
                200.0,
                6,
                true,
                null,
                3.5,
                2
        );
        entityManager.persistAndFlush(toledoHouse);

        unavailableProperty = new Property(
                "Estudio No Disponible",
                "Actualmente en reforma",
                "Madrid",
                "Apartamento",
                80.0,
                2,
                false,
                null,
                5.0,
                5
        );
        entityManager.persistAndFlush(unavailableProperty);
    }

    @Test
    void existsByAddress_WhenAddressExists_ReturnsTrue() {
        assertTrue(propertyRepository.existsByAddress("Apartamento Centro Madrid"));
    }

    @Test
    void existsByAddress_WhenAddressDoesNotExist_ReturnsFalse() {
        assertFalse(propertyRepository.existsByAddress("Calle Inexistente 99"));
    }

    @Test
    void findByAvailableTrue_ReturnsOnlyAvailableProperties() {
        List<Property> available = propertyRepository.findByAvailableTrue();

        assertEquals(2, available.size());
        assertTrue(available.stream().allMatch(Property::isAvailable));
    }

    @Test
    void searchProperties_WithDestinationAndTypeAndPrice_FiltersCorrectly() {
        List<Property> results = propertyRepository.searchProperties(
                "madrid",
                "apartamento",
                2,
                150.0,
                4.0,
                5,
                null,
                null,
                null,
                BookingStatus.CONFIRMED
        );

        assertEquals(1, results.size());
        assertEquals(madridApartment.getId(), results.get(0).getId());
    }

    @Test
    void searchProperties_WithFreeTextQuery_MatchesCityTitleOrType() {
        List<Property> results = propertyRepository.searchProperties(
                null,
                null,
                null,
                null,
                null,
                null,
                "toledo",
                null,
                null,
                BookingStatus.CONFIRMED
        );

        assertEquals(1, results.size());
        assertEquals(toledoHouse.getId(), results.get(0).getId());
    }

    @Test
    void searchProperties_WhenConfirmedBookingOverlaps_ExcludesProperty() {
        LocalDate bookedCheckIn = LocalDate.now().plusDays(10);
        LocalDate bookedCheckOut = LocalDate.now().plusDays(15);
        Booking confirmed = new Booking(
                madridApartment,
                tenant,
                bookedCheckIn,
                bookedCheckOut,
                2,
                600.0,
                BookingStatus.CONFIRMED
        );
        entityManager.persistAndFlush(confirmed);

        List<Property> results = propertyRepository.searchProperties(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                LocalDate.now().plusDays(12),
                LocalDate.now().plusDays(16),
                BookingStatus.CONFIRMED
        );

        assertEquals(1, results.size());
        assertEquals(toledoHouse.getId(), results.get(0).getId());
    }

    @Test
    void searchProperties_WhenBookingIsCancelledOrAdjacent_IncludesProperty() {
        LocalDate bookedCheckIn = LocalDate.now().plusDays(10);
        LocalDate bookedCheckOut = LocalDate.now().plusDays(15);

        Booking confirmed = new Booking(
                madridApartment,
                tenant,
                bookedCheckIn,
                bookedCheckOut,
                2,
                600.0,
                BookingStatus.CONFIRMED
        );
        Booking cancelled = new Booking(
                toledoHouse,
                tenant,
                LocalDate.now().plusDays(15),
                LocalDate.now().plusDays(20),
                2,
                1000.0,
                BookingStatus.CANCELLED
        );
        entityManager.persistAndFlush(confirmed);
        entityManager.persistAndFlush(cancelled);

        List<Property> results = propertyRepository.searchProperties(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                bookedCheckOut,
                LocalDate.now().plusDays(18),
                BookingStatus.CONFIRMED
        );

        assertEquals(2, results.size());
    }
}
