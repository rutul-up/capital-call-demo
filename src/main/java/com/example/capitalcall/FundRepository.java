package com.example.capitalcall;

import org.springframework.data.jpa.repository.JpaRepository;

interface FundRepository extends JpaRepository<Fund, Long> {
}
