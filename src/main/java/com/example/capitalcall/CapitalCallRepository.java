package com.example.capitalcall;

import java.math.BigDecimal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface CapitalCallRepository extends JpaRepository<CapitalCall, Long> {

    @Query("select coalesce(sum(c.amount), 0) from CapitalCall c where c.fund.id = :fundId")
    BigDecimal totalCalled(long fundId);
}
