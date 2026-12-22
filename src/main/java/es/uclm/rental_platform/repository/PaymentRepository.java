package es.uclm.rental_platform.repository;

import es.uclm.rental_platform.domain.Payment;
import es.uclm.rental_platform.domain.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.booking LEFT JOIN FETCH p.property ORDER BY p.paymentDate DESC")
    List<Payment> findAllWithDetailsOrderByPaymentDateDesc();

    List<Payment> findAllByOrderByPaymentDateDesc();

    List<Payment> findByStatusOrderByPaymentDateDesc(PaymentStatus status);

    List<Payment> findByBookingIdOrderByPaymentDateDesc(Long bookingId);

    List<Payment> findByPropertyIdOrderByPaymentDateDesc(Long propertyId);

    @Query("SELECT DISTINCT p.booking.id FROM Payment p WHERE p.status = :status AND p.booking.id IN :bookingIds")
    Set<Long> findBookingIdsByStatusAndBookingIdIn(@Param("status") PaymentStatus status, @Param("bookingIds") Collection<Long> bookingIds);
}

