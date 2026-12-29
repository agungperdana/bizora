package com.adp.bizora.investment;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

interface InvestmentTransactionRepository extends JpaRepository<InvestmentTransaction, Long> {

    @Query("""
            select coalesce(sum(t.amount), 0) from InvestmentTransaction t
            where t.investor.id = :investorId and t.type = :type""")
    BigDecimal sumAmount(@Param("investorId") Long investorId, @Param("type") TransactionType type);

    /** Rows of investor id, transaction type, total amount, and latest transaction date. */
    @Query("""
            select t.investor.id, t.type, sum(t.amount), max(t.transactionDate)
            from InvestmentTransaction t
            group by t.investor.id, t.type""")
    List<Object[]> totalsByInvestorAndType();

    @Query("""
            select t from InvestmentTransaction t join fetch t.investor
            where t.investor.id = :investorId
            order by t.transactionDate desc, t.id desc""")
    List<InvestmentTransaction> findByInvestor(@Param("investorId") Long investorId);

    @Query("""
            select t from InvestmentTransaction t join fetch t.investor
            order by t.transactionDate desc, t.id desc""")
    List<InvestmentTransaction> findRecent(Pageable pageable);
}
