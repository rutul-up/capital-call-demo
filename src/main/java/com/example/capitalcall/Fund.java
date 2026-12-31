package com.example.capitalcall;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import java.util.List;

@Entity
class Fund {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    @OneToMany(mappedBy = "fund")
    private List<Investor> investors;

    protected Fund() {
    }

    Long getId() {
        return id;
    }

    List<Investor> getInvestors() {
        return investors;
    }
}
