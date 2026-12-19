package es.uclm.rental_platform.service;

import es.uclm.rental_platform.domain.BookingStatus;
import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.repository.PropertyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PropertyServiceTest {

    @Mock
    private PropertyRepository propertyRepository;

    @InjectMocks
    private PropertyService propertyService;

    @Test
    void registerProperty_WhenValid_SavesAndReturnsProperty() {
        Property property = new Property("Calle Mayor 5", 90.0, "Apartamento", "Madrid", 4, true);
        when(propertyRepository.existsByAddress("Calle Mayor 5")).thenReturn(false);
        when(propertyRepository.save(property)).thenReturn(property);

        Property saved = propertyService.registerProperty(property);

        assertNotNull(saved);
        assertEquals("Calle Mayor 5", saved.getAddress());
        verify(propertyRepository).save(property);
    }

    @Test
    void registerProperty_WhenNull_ThrowsIllegalArgumentException() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> propertyService.registerProperty(null)
        );
        assertTrue(ex.getMessage().contains("nulo"));
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void registerProperty_WhenAddressAlreadyExists_ThrowsIllegalStateException() {
        Property property = new Property("Calle Mayor 5", 90.0, "Apartamento", "Madrid", 4, true);
        when(propertyRepository.existsByAddress("Calle Mayor 5")).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> propertyService.registerProperty(property));
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void registerProperty_WhenNegativePrice_ThrowsIllegalArgumentException() {
        Property property = new Property("Calle Mayor 5", -10.0, "Apartamento", "Madrid", 4, true);
        when(propertyRepository.existsByAddress("Calle Mayor 5")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> propertyService.registerProperty(property));
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void registerProperty_WhenCapacityZeroOrNegative_ThrowsIllegalArgumentException() {
        Property property = new Property("Calle Mayor 5", 90.0, "Apartamento", "Madrid", 0, true);
        when(propertyRepository.existsByAddress("Calle Mayor 5")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> propertyService.registerProperty(property));
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void getAllProperties_ReturnsAllFromRepository() {
        List<Property> expected = List.of(new Property("Calle A", 70.0, "Loft", "Toledo", 2, true));
        when(propertyRepository.findAll()).thenReturn(expected);

        List<Property> result = propertyService.getAllProperties();

        assertEquals(1, result.size());
        verify(propertyRepository).findAll();
    }

    @Test
    void getAllAvailableProperties_ReturnsAvailableFromRepository() {
        List<Property> expected = List.of(new Property("Calle B", 80.0, "Casa", "Cuenca", 3, true));
        when(propertyRepository.findByAvailableTrue()).thenReturn(expected);

        List<Property> result = propertyService.getAllAvailableProperties();

        assertEquals(1, result.size());
        verify(propertyRepository).findByAvailableTrue();
    }

    @Test
    void parseDate_WithValidIsoDate_ReturnsLocalDate() {
        assertEquals(LocalDate.of(2026, 12, 15), propertyService.parseDate(" 2026-12-15 "));
    }

    @Test
    void parseDate_WithNullBlankOrInvalid_ReturnsNull() {
        assertNull(propertyService.parseDate(null));
        assertNull(propertyService.parseDate("   "));
        assertNull(propertyService.parseDate("null"));
        assertNull(propertyService.parseDate("undefined"));
        assertNull(propertyService.parseDate("15/12/2026"));
    }

    @Test
    void search_WhenCheckInInPast_ReturnsError() {
        LocalDate past = LocalDate.now().minusDays(1);
        LocalDate future = LocalDate.now().plusDays(2);

        PropertySearchResult result = propertyService.search("Madrid", past, future, 2, null, null, null, null, null);

        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenCheckOutNotAfterCheckIn_ReturnsError() {
        LocalDate date = LocalDate.now().plusDays(5);

        PropertySearchResult result = propertyService.search("Madrid", date, date, 2, null, null, null, null, null);

        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenGuestsLessThanOne_ReturnsError() {
        PropertySearchResult result = propertyService.search("Madrid", (LocalDate) null, null, 0, null, null, null, null, null);

        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMaxPriceNegative_ReturnsError() {
        PropertySearchResult result = propertyService.search("Madrid", (LocalDate) null, null, 2, null, -5.0, null, null, null);

        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMinRatingOutOfRange_ReturnsError() {
        PropertySearchResult result = propertyService.search("Madrid", (LocalDate) null, null, 2, null, 100.0, 5.5, null, null);

        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMinReviewsNegative_ReturnsError() {
        PropertySearchResult result = propertyService.search("Madrid", (LocalDate) null, null, 2, null, 100.0, 4.0, -1, null);

        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenValid_NormalizesInputsAndDelegatesToRepository() {
        LocalDate checkin = LocalDate.now().plusDays(3);
        LocalDate checkout = LocalDate.now().plusDays(6);
        Property match = new Property("Piso Centro", 110.0, "Apartamento", "Madrid", 4, true);

        when(propertyRepository.searchProperties(
                "Madrid",
                null,
                2,
                150.0,
                null,
                null,
                "centro",
                checkin,
                checkout,
                BookingStatus.CONFIRMED
        )).thenReturn(List.of(match));

        PropertySearchResult result = propertyService.search(
                "  Madrid ",
                checkin,
                checkout,
                2,
                "   ",
                150.0,
                0.0,
                0,
                " centro "
        );

        assertFalse(result.hasError());
        assertEquals(1, result.getProperties().size());
        verify(propertyRepository).searchProperties(
                "Madrid",
                null,
                2,
                150.0,
                null,
                null,
                "centro",
                checkin,
                checkout,
                BookingStatus.CONFIRMED
        );
    }
}
