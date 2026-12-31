package com.example.capitalcall.payment;

import com.example.capitalcall.call.CapitalCall;
import com.example.capitalcall.fund.Investor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"capital_call_id", "reference"}))
class Payment {

    static final int MAX_REFERENCE_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "capital_call_id")
    private CapitalCall capitalCall;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Investor investor;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = MAX_REFERENCE_LENGTH)
    private String reference;

    protected Payment() {
    }

    Payment(CapitalCall capitalCall, Investor investor, BigDecimal amount, String reference) {
        this.capitalCall = capitalCall;
        this.investor = investor;
        this.amount = amount;
        this.reference = reference;
    }

    Long getId() {
        return id;
    }

    CapitalCall getCapitalCall() {
        return capitalCall;
    }

    Investor getInvestor() {
        return investor;
    }

    BigDecimal getAmount() {
        return amount;
    }

    String getReference() {
        return reference;
    }
}
