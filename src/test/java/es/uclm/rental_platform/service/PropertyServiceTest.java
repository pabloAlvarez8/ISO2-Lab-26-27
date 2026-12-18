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
    void registerProperty_WhenMinimumValidBoundariesZeroPriceAndCapacityOne_SavesAndReturnsProperty() {
        // Arrange (TC-R01: pricePerNight == 0.0, capacity == 1)
        Property property = new Property("Calle Límite 1", 0.0, "Apartamento", "Madrid", 1, true);
        when(propertyRepository.existsByAddress("Calle Límite 1")).thenReturn(false);
        when(propertyRepository.save(property)).thenReturn(property);

        // Act
        Property saved = propertyService.registerProperty(property);

        // Assert
        assertNotNull(saved);
        assertEquals(0.0, saved.getPricePerNight(), 0.001);
        assertEquals(1, saved.getCapacity());
        assertTrue(saved.isAvailable());
        verify(propertyRepository).save(property);
    }

    @Test
    void registerProperty_WhenMinPlusBoundariesAndAvailableFalse_PreservesAvailableFalse() {
        // Arrange (TC-R02: pricePerNight == 0.01, capacity == 2, available == false)
        Property property = new Property("Calle Sol 2", 0.01, "Apartamento", "Madrid", 2, true);
        property.setAvailable(false);
        when(propertyRepository.existsByAddress("Calle Sol 2")).thenReturn(false);
        when(propertyRepository.save(property)).thenReturn(property);

        // Act
        Property saved = propertyService.registerProperty(property);

        // Assert
        assertNotNull(saved);
        assertEquals(0.01, saved.getPricePerNight(), 0.0001);
        assertEquals(2, saved.getCapacity());
        assertFalse(saved.isAvailable());
        verify(propertyRepository).save(property);
    }

    @Test
    void registerProperty_WhenAddressAndTextFieldsNullAndMaxBoundaries_SkipsDuplicateCheckAndSaves() {
        // Arrange (TC-R04: address/title/city/destination/type/propertyType == null, extremos superiores)
        Property property = new Property();
        property.setPricePerNight(Double.MAX_VALUE);
        property.setCapacity(Integer.MAX_VALUE);
        when(propertyRepository.save(property)).thenReturn(property);

        // Act
        Property saved = propertyService.registerProperty(property);

        // Assert
        assertNotNull(saved);
        assertNull(saved.getAddress());
        assertEquals(Double.MAX_VALUE, saved.getPricePerNight());
        assertEquals(Integer.MAX_VALUE, saved.getCapacity());
        verify(propertyRepository, never()).existsByAddress(any());
        verify(propertyRepository).save(property);
    }

    @Test
    void registerProperty_WhenAddressIsEmptyStringAndNotDuplicate_ChecksExistenceAndSaves() {
        // Arrange (TC-R05: address == "")
        Property property = new Property("", 1.0, "Apartamento", "Madrid", 1, true);
        when(propertyRepository.existsByAddress("")).thenReturn(false);
        when(propertyRepository.save(property)).thenReturn(property);

        // Act
        Property saved = propertyService.registerProperty(property);

        // Assert
        assertNotNull(saved);
        assertEquals("", saved.getAddress());
        verify(propertyRepository).existsByAddress("");
        verify(propertyRepository).save(property);
    }

    @Test
    void registerProperty_WhenPriceIsMinusZeroPointZeroOne_ThrowsIllegalArgumentException() {
        // Arrange (TC-R08: pricePerNight == -0.01)
        Property property = new Property("Calle Mayor 5", -0.01, "Apartamento", "Madrid", 4, true);
        when(propertyRepository.existsByAddress("Calle Mayor 5")).thenReturn(false);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> propertyService.registerProperty(property));
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void registerProperty_WhenPriceIsNegativeDoubleMaxValue_ThrowsIllegalArgumentException() {
        // Arrange (TC-R10: pricePerNight == -Double.MAX_VALUE)
        Property property = new Property("Calle Mayor 5", -Double.MAX_VALUE, "Apartamento", "Madrid", 4, true);
        when(propertyRepository.existsByAddress("Calle Mayor 5")).thenReturn(false);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> propertyService.registerProperty(property));
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void registerProperty_WhenCapacityIsMinusOne_ThrowsIllegalArgumentException() {
        // Arrange (TC-R12: capacity == -1)
        Property property = new Property("Calle Mayor 5", 90.0, "Apartamento", "Madrid", -1, true);
        when(propertyRepository.existsByAddress("Calle Mayor 5")).thenReturn(false);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> propertyService.registerProperty(property));
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void registerProperty_WhenCapacityIsIntegerMinValue_ThrowsIllegalArgumentException() {
        // Arrange (TC-R13: capacity == Integer.MIN_VALUE)
        Property property = new Property("Calle Mayor 5", 90.0, "Apartamento", "Madrid", Integer.MIN_VALUE, true);
        when(propertyRepository.existsByAddress("Calle Mayor 5")).thenReturn(false);

        // Act & Assert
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
    void parseDate_WhenLeapYearDate_ReturnsLocalDate() {
        // Arrange (TC-P02: fecha bisiesta válida)
        String input = "2024-02-29";

        // Act
        LocalDate result = propertyService.parseDate(input);

        // Assert
        assertEquals(LocalDate.of(2024, 2, 29), result);
    }

    @Test
    void parseDate_WhenFirstDayOfYear_ReturnsLocalDate() {
        // Arrange (TC-P03a: primer día del año)
        String input = "2026-01-01";

        // Act
        LocalDate result = propertyService.parseDate(input);

        // Assert
        assertEquals(LocalDate.of(2026, 1, 1), result);
    }

    @Test
    void parseDate_WhenLastDayOfYear_ReturnsLocalDate() {
        // Arrange (TC-P03b: último día del año)
        String input = "2026-12-31";

        // Act
        LocalDate result = propertyService.parseDate(input);

        // Assert
        assertEquals(LocalDate.of(2026, 12, 31), result);
    }

    @Test
    void parseDate_WhenEmptyString_ReturnsNull() {
        // Arrange (TC-P05: cadena vacía exacta)
        String input = "";

        // Act
        LocalDate result = propertyService.parseDate(input);

        // Assert
        assertNull(result);
    }

    @Test
    void parseDate_WhenNullLiteralUppercaseWithSpaces_ReturnsNull() {
        // Arrange (TC-P08: literal "null" en mayúsculas con espacios)
        String input = "  NULL  ";

        // Act
        LocalDate result = propertyService.parseDate(input);

        // Assert
        assertNull(result);
    }

    @Test
    void parseDate_WhenUndefinedLiteralMixedCaseWithSpaces_ReturnsNull() {
        // Arrange (TC-P10: literal "undefined" con mayúscula y espacios)
        String input = " Undefined ";

        // Act
        LocalDate result = propertyService.parseDate(input);

        // Assert
        assertNull(result);
    }

    @Test
    void parseDate_WhenNonLeapYearFeb29_ReturnsNull() {
        // Arrange (TC-P12: 29 de febrero en año no bisiesto)
        String input = "2026-02-29";

        // Act
        LocalDate result = propertyService.parseDate(input);

        // Assert
        assertNull(result);
    }

    @Test
    void parseDate_WhenMonthOutOfRange_ReturnsNull() {
        // Arrange (TC-P13a: mes 13 fuera de rango)
        String input = "2026-13-01";

        // Act
        LocalDate result = propertyService.parseDate(input);

        // Assert
        assertNull(result);
    }

    @Test
    void parseDate_WhenIsoWithoutLeadingZeros_ReturnsNull() {
        // Arrange (TC-P13b: fecha ISO sin ceros a la izquierda)
        String input = "2026-1-5";

        // Act
        LocalDate result = propertyService.parseDate(input);

        // Assert
        assertNull(result);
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

    @Test
    void search_WhenAllParametersNull_DelegatesAllNullsToRepository() {
        // Arrange (TC-S01: todos los parámetros a null)
        when(propertyRepository.searchProperties(
                null, null, null, null, null, null, null, null, null, BookingStatus.CONFIRMED
        )).thenReturn(List.of());

        // Act
        PropertySearchResult result = propertyService.search(
                null, (LocalDate) null, null, null, null, null, null, null, null
        );

        // Assert
        assertFalse(result.hasError());
        assertTrue(result.getProperties().isEmpty());
        verify(propertyRepository).searchProperties(
                null, null, null, null, null, null, null, null, null, BookingStatus.CONFIRMED
        );
    }

    @Test
    void search_WhenMinimumValidBoundaries_NormalizesZerosAndDelegatesToRepository() {
        // Arrange (TC-S02: fronteras mínimas válidas)
        LocalDate checkin = LocalDate.now();
        LocalDate checkout = checkin.plusDays(1);
        Property match = new Property("Casa A", 0.0, "Casa", "A", 1, true);
        when(propertyRepository.searchProperties(
                "A", "Casa", 1, 0.0, null, null, null, checkin, checkout, BookingStatus.CONFIRMED
        )).thenReturn(List.of(match));

        // Act
        PropertySearchResult result = propertyService.search(
                "A", checkin, checkout, 1, "Casa", 0.0, 0.0, 0, ""
        );

        // Assert
        assertFalse(result.hasError());
        assertEquals(1, result.getProperties().size());
        verify(propertyRepository).searchProperties(
                "A", "Casa", 1, 0.0, null, null, null, checkin, checkout, BookingStatus.CONFIRMED
        );
    }

    @Test
    void search_WhenCheckInOnlyAndMinPlusBoundaries_PreservesPositiveRatingAndReviews() {
        // Arrange (TC-S03: solo checkin válido, fronteras min+ε / min+1, D9=T y D10=T)
        LocalDate checkin = LocalDate.now().plusDays(1);
        Property match = new Property("Piso Sol", 50.0, "Piso", "Madrid", 2, true);
        when(propertyRepository.searchProperties(
                null, "Piso", 2, 0.01, 0.01, 1, "sol", checkin, null, BookingStatus.CONFIRMED
        )).thenReturn(List.of(match));

        // Act
        PropertySearchResult result = propertyService.search(
                "", checkin, null, 2, "Piso", 0.01, 0.01, 1, "sol"
        );

        // Assert
        assertFalse(result.hasError());
        assertEquals(1, result.getProperties().size());
        verify(propertyRepository).searchProperties(
                null, "Piso", 2, 0.01, 0.01, 1, "sol", checkin, null, BookingStatus.CONFIRMED
        );
    }

    @Test
    void search_WhenCheckOutOnlyAndMaxBoundaries_PreservesMaxValuesAndSkipsCheckOutValidation() {
        // Arrange (TC-S04: solo checkout, extremos superiores y minRating == 5.0)
        LocalDate checkout = LocalDate.now().minusDays(1);
        Property match = new Property("Villa Toledo", 300.0, "Villa", "Toledo", 8, true);
        when(propertyRepository.searchProperties(
                "Toledo", "Villa", Integer.MAX_VALUE, Double.MAX_VALUE, 5.0,
                Integer.MAX_VALUE, null, null, checkout, BookingStatus.CONFIRMED
        )).thenReturn(List.of(match));

        // Act
        PropertySearchResult result = propertyService.search(
                "  Toledo ", null, checkout, Integer.MAX_VALUE, "Villa",
                Double.MAX_VALUE, 5.0, Integer.MAX_VALUE, "   "
        );

        // Assert
        assertFalse(result.hasError());
        assertEquals(1, result.getProperties().size());
        verify(propertyRepository).searchProperties(
                "Toledo", "Villa", Integer.MAX_VALUE, Double.MAX_VALUE, 5.0,
                Integer.MAX_VALUE, null, null, checkout, BookingStatus.CONFIRMED
        );
    }

    @Test
    void search_WhenMaxMinusRatingAndTwoReviews_PreservesFiltersAndDelegates() {
        // Arrange (TC-S05b: minRating == 4.99, minReviews == 2, estancia de 2 noches)
        LocalDate checkin = LocalDate.now().plusDays(2);
        LocalDate checkout = checkin.plusDays(2);
        Property match = new Property("Casa Cuenca", 120.0, "Casa", "Cuenca", 4, true);
        when(propertyRepository.searchProperties(
                "Cuenca", null, 2, 150.0, 4.99, 2, null, checkin, checkout, BookingStatus.CONFIRMED
        )).thenReturn(List.of(match));

        // Act
        PropertySearchResult result = propertyService.search(
                "Cuenca", checkin, checkout, 2, "", 150.0, 4.99, 2, null
        );

        // Assert
        assertFalse(result.hasError());
        assertEquals(1, result.getProperties().size());
        verify(propertyRepository).searchProperties(
                "Cuenca", null, 2, 150.0, 4.99, 2, null, checkin, checkout, BookingStatus.CONFIRMED
        );
    }

    @Test
    void search_WhenAllNineParametersProvidedAndNonEmpty_DelegatesAllFiltersIntact() {
        // Arrange (TC-S05c: los 9 parámetros informados y no vacíos, ninguno normalizado a null)
        LocalDate checkin = LocalDate.now().plusDays(4);
        LocalDate checkout = checkin.plusDays(3);
        Property match = new Property("Apartamento Triana", 180.0, "Apartamento", "Sevilla", 4, true);
        when(propertyRepository.searchProperties(
                "Sevilla", "Apartamento", 3, 200.0, 4.5, 5, "triana", checkin, checkout, BookingStatus.CONFIRMED
        )).thenReturn(List.of(match));

        // Act
        PropertySearchResult result = propertyService.search(
                "Sevilla", checkin, checkout, 3, "Apartamento", 200.0, 4.5, 5, "triana"
        );

        // Assert
        assertFalse(result.hasError());
        assertEquals(1, result.getProperties().size());
        verify(propertyRepository).searchProperties(
                "Sevilla", "Apartamento", 3, 200.0, 4.5, 5, "triana", checkin, checkout, BookingStatus.CONFIRMED
        );
    }

    @Test
    void search_WhenCheckInFarInPastWithCheckOut_ReturnsError() {
        // Arrange (TC-S07: checkin == hoy - 30 con checkout informado)
        LocalDate farPast = LocalDate.now().minusDays(30);
        LocalDate checkout = LocalDate.now().plusDays(1);

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", farPast, checkout, 2, null, null, null, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenCheckOutBeforeCheckIn_ReturnsError() {
        // Arrange (TC-S09: checkout == checkin - 1)
        LocalDate checkin = LocalDate.now().plusDays(5);
        LocalDate checkout = checkin.minusDays(1);

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", checkin, checkout, 2, null, null, null, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenCheckInInPastAndCheckOutNull_ReturnsError() {
        // Arrange (TC-S10: D4 C4a=T, C4b=T — solo checkin en el pasado)
        LocalDate pastCheckIn = LocalDate.now().minusDays(1);

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", pastCheckIn, null, 2, null, null, null, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenGuestsIsMinusOne_ReturnsError() {
        // Arrange (TC-S12: guests == -1)

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", (LocalDate) null, null, -1, null, null, null, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenGuestsIsIntegerMinValue_ReturnsError() {
        // Arrange (TC-S13: guests == Integer.MIN_VALUE)

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", (LocalDate) null, null, Integer.MIN_VALUE, null, null, null, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMaxPriceIsMinusZeroPointZeroOne_ReturnsError() {
        // Arrange (TC-S14: maxPrice == -0.01)

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", (LocalDate) null, null, 2, null, -0.01, null, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMaxPriceIsNegativeDoubleMaxValue_ReturnsError() {
        // Arrange (TC-S16: maxPrice == -Double.MAX_VALUE)

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", (LocalDate) null, null, 2, null, -Double.MAX_VALUE, null, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMinRatingIsMinusZeroPointZeroOne_ReturnsError() {
        // Arrange (TC-S17: D7 C7b=T — minRating == -0.01)

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", (LocalDate) null, null, 2, null, 100.0, -0.01, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMinRatingIsNegativeDoubleMaxValue_ReturnsError() {
        // Arrange (TC-S18: D7 C7b=T — minRating == -Double.MAX_VALUE)

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", (LocalDate) null, null, 2, null, 100.0, -Double.MAX_VALUE, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMinRatingIsFivePointZeroOne_ReturnsError() {
        // Arrange (TC-S19: D7 C7c=T — minRating == 5.01)

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", (LocalDate) null, null, 2, null, 100.0, 5.01, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMinRatingIsDoubleMaxValue_ReturnsError() {
        // Arrange (TC-S21: D7 C7c=T — minRating == Double.MAX_VALUE)

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", (LocalDate) null, null, 2, null, 100.0, Double.MAX_VALUE, null, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void search_WhenMinReviewsIsIntegerMinValue_ReturnsError() {
        // Arrange (TC-S23: minReviews == Integer.MIN_VALUE)

        // Act
        PropertySearchResult result = propertyService.search(
                "Madrid", (LocalDate) null, null, 2, null, 100.0, 4.0, Integer.MIN_VALUE, null
        );

        // Assert
        assertTrue(result.hasError());
        verifyNoInteractions(propertyRepository);
    }
}
