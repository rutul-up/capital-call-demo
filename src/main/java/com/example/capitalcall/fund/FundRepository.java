package com.example.capitalcall.fund;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;

public interface FundRepository extends JpaRepository<Fund, Long> {

    /** Locks the fund until the transaction ends, and fails at once if it is already locked. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "0"))
    @Query("select f from Fund f where f.id = :id")
    Optional<Fund> findByIdForUpdate(long id);
}
