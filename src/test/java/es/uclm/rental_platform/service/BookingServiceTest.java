package es.uclm.rental_platform.service;

import es.uclm.rental_platform.domain.Booking;
import es.uclm.rental_platform.domain.BookingStatus;
import es.uclm.rental_platform.domain.Property;
import es.uclm.rental_platform.persistence.User;
import es.uclm.rental_platform.persistence.UserRepository;
import es.uclm.rental_platform.repository.BookingRepository;
import es.uclm.rental_platform.repository.PropertyRepository;
import es.uclm.rental_platform.service.exception.BookingNotFoundException;
import es.uclm.rental_platform.service.exception.BookingOverlapException;
import es.uclm.rental_platform.service.exception.ExceededCapacityException;
import es.uclm.rental_platform.service.exception.InvalidBookingDatesException;
import es.uclm.rental_platform.service.exception.UnauthorizedBookingActionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private BookingService bookingService;

    private Property sampleProperty;
    private User sampleTenant;

    @BeforeEach
    void setUp() {
        sampleProperty = new Property("Calle Luna 5, Toledo", 100.0, "Piso", "Toledo", 4, true);
        sampleProperty.setAddress("Calle Luna 5, Toledo");
        // Establecer id simulado mediante reflection o fixture
        try {
            var idField = Property.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(sampleProperty, 10L);
        } catch (Exception ignored) {}

        sampleTenant = new User("María López", "maria@example.com", "hashPassword", "TENANT");
        sampleTenant.setId(1L);
    }

    @Test
    void createBooking_Success_WhenDirectBookingTrue_ConfirmsAndCalculatesPrice() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(8); // 3 noches

        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleTenant));
        when(bookingRepository.findOverlappingBookings(10L, BookingStatus.CONFIRMED, checkIn, checkOut))
                .thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Booking result = bookingService.createBooking(10L, 1L, checkIn, checkOut, 2);

        assertNotNull(result);
        assertEquals(300.0, result.getTotalPrice(), 0.001);
        assertEquals(BookingStatus.CONFIRMED, result.getStatus());
        assertEquals(2, result.getGuests());
        assertEquals(sampleProperty, result.getProperty());
        assertEquals(sampleTenant, result.getTenant());
        verify(bookingRepository, times(1)).save(any(Booking.class));
    }

    @Test
    void createBooking_Success_WhenDirectBookingFalse_SetsPendingStatus() {
        sampleProperty.setDirectBooking(false);
        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = LocalDate.now().plusDays(4); // 2 noches

        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleTenant));
        when(bookingRepository.findOverlappingBookings(10L, BookingStatus.CONFIRMED, checkIn, checkOut))
                .thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Booking result = bookingService.createBooking(10L, 1L, checkIn, checkOut, 3);

        assertNotNull(result);
        assertEquals(200.0, result.getTotalPrice(), 0.001);
        assertEquals(BookingStatus.PENDING, result.getStatus());
    }

    @Test
    void createBooking_ThrowsInvalidBookingDatesException_WhenDatesAreNull() {
        assertThrows(InvalidBookingDatesException.class, () ->
                bookingService.createBooking(10L, 1L, null, LocalDate.now().plusDays(2), 2));
        assertThrows(InvalidBookingDatesException.class, () ->
                bookingService.createBooking(10L, 1L, LocalDate.now().plusDays(1), null, 2));
    }

    @Test
    void createBooking_ThrowsInvalidBookingDatesException_WhenCheckInNotBeforeCheckOut() {
        LocalDate date = LocalDate.now().plusDays(2);
        assertThrows(InvalidBookingDatesException.class, () ->
                bookingService.createBooking(10L, 1L, date, date, 2));

        assertThrows(InvalidBookingDatesException.class, () ->
                bookingService.createBooking(10L, 1L, date, date.minusDays(1), 2));
    }

    @Test
    void createBooking_ThrowsInvalidBookingDatesException_WhenCheckInInThePast() {
        LocalDate pastCheckIn = LocalDate.now().minusDays(1);
        LocalDate checkOut = LocalDate.now().plusDays(2);

        assertThrows(InvalidBookingDatesException.class, () ->
                bookingService.createBooking(10L, 1L, pastCheckIn, checkOut, 2));
    }

    @Test
    void createBooking_ThrowsExceededCapacityException_WhenGuestsZeroOrNegative() {
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = LocalDate.now().plusDays(3);

        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));

        assertThrows(ExceededCapacityException.class, () ->
                bookingService.createBooking(10L, 1L, checkIn, checkOut, 0));
        assertThrows(ExceededCapacityException.class, () ->
                bookingService.createBooking(10L, 1L, checkIn, checkOut, -1));
    }

    @Test
    void createBooking_ThrowsExceededCapacityException_WhenGuestsExceedsCapacity() {
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = LocalDate.now().plusDays(3);

        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty)); // capacity: 4

        assertThrows(ExceededCapacityException.class, () ->
                bookingService.createBooking(10L, 1L, checkIn, checkOut, 5));
    }

    @Test
    void createBooking_ThrowsBookingOverlapException_WhenOverlappingBookingExists() {
        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = LocalDate.now().plusDays(5);

        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleTenant));

        Booking existingBooking = new Booking(sampleProperty, sampleTenant, checkIn, checkOut, 2, 300.0, BookingStatus.CONFIRMED);
        when(bookingRepository.findOverlappingBookings(10L, BookingStatus.CONFIRMED, checkIn, checkOut))
                .thenReturn(List.of(existingBooking));

        assertThrows(BookingOverlapException.class, () ->
                bookingService.createBooking(10L, 1L, checkIn, checkOut, 2));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createBooking_WhenMinimumBoundariesTodayOneNightOneGuest_ConfirmsAndCalculatesPrice() {
        // Arrange (TC-01: checkIn == hoy, 1 noche, guests == 1, directBooking == true)
        LocalDate checkIn = LocalDate.now();
        LocalDate checkOut = checkIn.plusDays(1);

        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleTenant));
        when(bookingRepository.findOverlappingBookings(10L, BookingStatus.CONFIRMED, checkIn, checkOut))
                .thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Booking result = bookingService.createBooking(10L, 1L, checkIn, checkOut, 1);

        // Assert
        assertNotNull(result);
        assertEquals(100.0, result.getTotalPrice(), 0.001);
        assertEquals(BookingStatus.CONFIRMED, result.getStatus());
        assertEquals(1, result.getGuests());
        assertEquals(checkIn, result.getCheckIn());
        assertEquals(checkOut, result.getCheckOut());
        verify(bookingRepository, times(1)).save(any(Booking.class));
    }

    @Test
    void createBooking_WhenCheckInTomorrowTwoGuestsAndDirectBookingFalse_SetsPendingStatus() {
        // Arrange (TC-02: checkIn == hoy + 1, 2 noches, guests == 2, directBooking == false)
        sampleProperty.setDirectBooking(false);
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = checkIn.plusDays(2);

        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleTenant));
        when(bookingRepository.findOverlappingBookings(10L, BookingStatus.CONFIRMED, checkIn, checkOut))
                .thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Booking result = bookingService.createBooking(10L, 1L, checkIn, checkOut, 2);

        // Assert
        assertNotNull(result);
        assertEquals(200.0, result.getTotalPrice(), 0.001);
        assertEquals(BookingStatus.PENDING, result.getStatus());
        assertEquals(2, result.getGuests());
        verify(bookingRepository, times(1)).save(any(Booking.class));
    }

    @Test
    void createBooking_WhenGuestsEqualsMaxCapacityAndZeroPrice_SetsPendingAndZeroTotal() {
        // Arrange (TC-04: guests == capacity (4), pricePerNight == 0.0, directBooking == false)
        sampleProperty.setDirectBooking(false);
        sampleProperty.setPricePerNight(0.0);
        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = checkIn.plusDays(2);

        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleTenant));
        when(bookingRepository.findOverlappingBookings(10L, BookingStatus.CONFIRMED, checkIn, checkOut))
                .thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Booking result = bookingService.createBooking(10L, 1L, checkIn, checkOut, 4);

        // Assert
        assertNotNull(result);
        assertEquals(0.0, result.getTotalPrice(), 0.001);
        assertEquals(BookingStatus.PENDING, result.getStatus());
        assertEquals(4, result.getGuests());
        verify(bookingRepository, times(1)).save(any(Booking.class));
    }

    @Test
    void createBooking_WhenBothDatesAreNull_ThrowsInvalidBookingDatesException() {
        // Arrange (TC-07: checkIn == null && checkOut == null)

        // Act & Assert
        assertThrows(InvalidBookingDatesException.class, () ->
                bookingService.createBooking(10L, 1L, null, null, 2));
        verifyNoInteractions(propertyRepository, userRepository, bookingRepository);
    }

    @Test
    void createBooking_WhenCheckInIsFarInThePast_ThrowsInvalidBookingDatesException() {
        // Arrange (TC-11: checkIn == hoy - 30)
        LocalDate farPastCheckIn = LocalDate.now().minusDays(30);
        LocalDate checkOut = LocalDate.now().plusDays(1);

        // Act & Assert
        assertThrows(InvalidBookingDatesException.class, () ->
                bookingService.createBooking(10L, 1L, farPastCheckIn, checkOut, 2));
        verifyNoInteractions(propertyRepository, userRepository, bookingRepository);
    }

    @Test
    void createBooking_WhenPropertyNotFound_ThrowsIllegalArgumentException() {
        // Arrange (TC-12: D4 rama vacía con propertyId inexistente)
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = checkIn.plusDays(2);
        when(propertyRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                bookingService.createBooking(999L, 1L, checkIn, checkOut, 2));
        verifyNoInteractions(userRepository, bookingRepository);
    }

    @Test
    void createBooking_WhenPropertyIdIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-13: propertyId == null)
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = checkIn.plusDays(2);
        when(propertyRepository.findById(null)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                bookingService.createBooking(null, 1L, checkIn, checkOut, 2));
        verifyNoInteractions(userRepository, bookingRepository);
    }

    @Test
    void createBooking_WhenGuestsIsIntegerMinValue_ThrowsExceededCapacityException() {
        // Arrange (TC-16: extremo inferior VL pesada)
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = checkIn.plusDays(2);
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));

        // Act & Assert
        assertThrows(ExceededCapacityException.class, () ->
                bookingService.createBooking(10L, 1L, checkIn, checkOut, Integer.MIN_VALUE));
        verifyNoInteractions(userRepository, bookingRepository);
    }

    @Test
    void createBooking_WhenGuestsIsIntegerMaxValue_ThrowsExceededCapacityException() {
        // Arrange (TC-18: extremo superior VL pesada)
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = checkIn.plusDays(2);
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));

        // Act & Assert
        assertThrows(ExceededCapacityException.class, () ->
                bookingService.createBooking(10L, 1L, checkIn, checkOut, Integer.MAX_VALUE));
        verifyNoInteractions(userRepository, bookingRepository);
    }

    @Test
    void createBooking_WhenTenantNotFound_ThrowsIllegalArgumentException() {
        // Arrange (TC-19: D7 rama vacía con tenantId inexistente)
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = checkIn.plusDays(2);
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                bookingService.createBooking(10L, 999L, checkIn, checkOut, 2));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void createBooking_WhenTenantIdIsNull_ThrowsIllegalArgumentException() {
        // Arrange (TC-20: tenantId == null)
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = checkIn.plusDays(2);
        when(propertyRepository.findById(10L)).thenReturn(Optional.of(sampleProperty));
        when(userRepository.findById(null)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                bookingService.createBooking(10L, null, checkIn, checkOut, 2));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void cancelBooking_Success_WhenRequestedByTenant() {
        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = LocalDate.now().plusDays(5);
        Booking booking = new Booking(sampleProperty, sampleTenant, checkIn, checkOut, 2, 300.0, BookingStatus.CONFIRMED);
        booking.setId(99L);

        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Booking cancelled = bookingService.cancelBooking(99L, 1L);

        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
        verify(bookingRepository, times(1)).save(booking);
    }

    @Test
    void cancelBooking_ThrowsUnauthorized_WhenUserIsNotTheTenant() {
        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = LocalDate.now().plusDays(5);
        Booking booking = new Booking(sampleProperty, sampleTenant, checkIn, checkOut, 2, 300.0, BookingStatus.CONFIRMED);
        booking.setId(99L);

        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));

        assertThrows(UnauthorizedBookingActionException.class, () ->
                bookingService.cancelBooking(99L, 999L)); // Otro usuario no autorizado

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void cancelBooking_WhenStatusIsPending_CancelsAndSaves() {
        // Arrange (TC-C02: estado inicial PENDING)
        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = LocalDate.now().plusDays(5);
        Booking booking = new Booking(sampleProperty, sampleTenant, checkIn, checkOut, 2, 300.0, BookingStatus.PENDING);
        booking.setId(99L);

        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Booking cancelled = bookingService.cancelBooking(99L, 1L);

        // Assert
        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
        verify(bookingRepository, times(1)).save(booking);
    }

    @Test
    void cancelBooking_WhenAlreadyCancelled_RemainsCancelledAndSaves() {
        // Arrange (TC-C03: estado inicial CANCELLED, idempotencia actual)
        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = LocalDate.now().plusDays(5);
        Booking booking = new Booking(sampleProperty, sampleTenant, checkIn, checkOut, 2, 300.0, BookingStatus.CANCELLED);
        booking.setId(99L);

        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Booking cancelled = bookingService.cancelBooking(99L, 1L);

        // Assert
        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
        verify(bookingRepository, times(1)).save(booking);
    }

    @Test
    void cancelBooking_WhenBookingNotFound_ThrowsBookingNotFoundException() {
        // Arrange (TC-C04: D1 rama vacía con bookingId inexistente)
        when(bookingRepository.findById(404L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(BookingNotFoundException.class, () ->
                bookingService.cancelBooking(404L, 1L));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void cancelBooking_WhenBookingIdIsNull_ThrowsBookingNotFoundException() {
        // Arrange (TC-C05: bookingId == null)
        when(bookingRepository.findById(null)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(BookingNotFoundException.class, () ->
                bookingService.cancelBooking(null, 1L));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void cancelBooking_WhenUserIdIsNull_ThrowsUnauthorizedAndDoesNotModifyStatus() {
        // Arrange (TC-C07: userId == null, sin NullPointerException ni mutación de estado)
        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = LocalDate.now().plusDays(5);
        Booking booking = new Booking(sampleProperty, sampleTenant, checkIn, checkOut, 2, 300.0, BookingStatus.CONFIRMED);
        booking.setId(99L);

        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));

        // Act & Assert
        assertThrows(UnauthorizedBookingActionException.class, () ->
                bookingService.cancelBooking(99L, null));
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void getBookingById_ThrowsBookingNotFoundException_WhenNotFound() {
        when(bookingRepository.findById(123L)).thenReturn(Optional.empty());

        assertThrows(BookingNotFoundException.class, () ->
                bookingService.getBookingById(123L));
    }
}
