package com.example.capitalcall.call;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CapitalCallRepository extends JpaRepository<CapitalCall, Long> {

    @Query("select coalesce(sum(c.amount), 0) from CapitalCall c where c.fund.id = :fundId")
    BigDecimal totalCalled(long fundId);

    /** Locks the call until the transaction ends, so payments against it are recorded one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CapitalCall> findWithLockById(Long id);
}
