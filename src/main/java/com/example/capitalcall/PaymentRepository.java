package com.example.capitalcall;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByCapitalCallId(Long capitalCallId);

    Optional<Payment> findByCapitalCallIdAndReference(Long capitalCallId, String reference);
}
