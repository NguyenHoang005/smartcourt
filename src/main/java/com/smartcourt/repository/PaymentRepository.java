package com.smartcourt.repository;

import com.smartcourt.entity.Payment;
import com.smartcourt.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /** Tìm payment theo mã giao dịch — dùng để chống xử lý trùng webhook. */
    Optional<Payment> findByTransactionId(String transactionId);

    /** Khóa dòng Payment khi xử lý callback để tránh 2 webhook trùng đến cùng lúc. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.transactionId = :transactionId")
    Optional<Payment> findByTransactionIdWithLock(@Param("transactionId") String transactionId);

    List<Payment> findByBookingIdOrderByCreatedAtDesc(Long bookingId);

    List<Payment> findByStatusOrderByCreatedAtDesc(PaymentStatus status);
}
