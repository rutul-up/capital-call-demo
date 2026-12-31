package com.example.capitalcall.fund;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import java.util.List;

@Entity
public class Fund {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    @OneToMany(mappedBy = "fund")
    private List<Investor> investors;

    protected Fund() {
    }

    public Long getId() {
        return id;
    }

    public List<Investor> getInvestors() {
        return investors;
    }
}
