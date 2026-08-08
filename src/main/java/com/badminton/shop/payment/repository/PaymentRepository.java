package com.badminton.shop.payment.repository;

import com.badminton.shop.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findTopByOrderIdOrderByCreatedAtDesc(Long orderId);
    Optional<Payment> findByTransactionId(String transactionId);
}
