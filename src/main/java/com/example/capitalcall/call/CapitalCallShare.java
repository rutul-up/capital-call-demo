package com.example.capitalcall.call;

import com.example.capitalcall.fund.Investor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;

@Entity
public class CapitalCallShare {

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

    public Investor getInvestor() {
        return investor;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
