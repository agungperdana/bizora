package com.adp.bizora.investment;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

interface InvestorRepository extends JpaRepository<Investor, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Investor i where i.id = :id")
    Optional<Investor> findByIdForUpdate(@Param("id") Long id);
}
