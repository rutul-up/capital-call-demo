package com.example.capitalcall;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface CapitalCallRepository extends JpaRepository<CapitalCall, Long> {

    /** Locks the call until the transaction ends, so payments against it are recorded one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CapitalCall> findWithLockById(Long id);
}
