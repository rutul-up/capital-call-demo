package com.example.capitalcall;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;

@Entity
class CapitalCallShare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private CapitalCall capitalCall;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Investor investor;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    protected CapitalCallShare() {
    }

    CapitalCallShare(CapitalCall capitalCall, Investor investor, BigDecimal amount) {
        this.capitalCall = capitalCall;
        this.investor = investor;
        this.amount = amount;
    }

    Investor getInvestor() {
        return investor;
    }

    BigDecimal getAmount() {
        return amount;
    }
}
