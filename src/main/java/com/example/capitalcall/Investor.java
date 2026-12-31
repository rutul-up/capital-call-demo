package com.example.capitalcall;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;

@Entity
class Investor {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Fund fund;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal commitment;

    protected Investor() {
    }

    Long getId() {
        return id;
    }

    String getName() {
        return name;
    }

    BigDecimal getCommitment() {
        return commitment;
    }
}
