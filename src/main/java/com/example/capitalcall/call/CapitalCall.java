package com.example.capitalcall.call;

import com.example.capitalcall.fund.Fund;
import com.example.capitalcall.fund.Investor;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
public class CapitalCall {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Fund fund;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate dueDate;

    @OneToMany(mappedBy = "capitalCall", cascade = CascadeType.PERSIST)
    @OrderBy("investor.id")
    private List<CapitalCallShare> shares = new ArrayList<>();

    protected CapitalCall() {
    }

    CapitalCall(Fund fund, BigDecimal amount, LocalDate dueDate) {
        this.fund = fund;
        this.amount = amount;
        this.dueDate = dueDate;
    }

    void addShare(Investor investor, BigDecimal shareAmount) {
        shares.add(new CapitalCallShare(this, investor, shareAmount));
    }

    public Long getId() {
        return id;
    }

    Fund getFund() {
        return fund;
    }

    BigDecimal getAmount() {
        return amount;
    }

    LocalDate getDueDate() {
        return dueDate;
    }

    public List<CapitalCallShare> getShares() {
        return shares;
    }
}
