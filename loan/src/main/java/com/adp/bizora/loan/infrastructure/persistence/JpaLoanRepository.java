package com.adp.bizora.loan.infrastructure.persistence;

import com.adp.bizora.loan.domain.Loan;
import com.adp.bizora.loan.domain.LoanId;
import com.adp.bizora.loan.domain.LoanRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaLoanRepository implements LoanRepository {
    private final EntityManager entityManager;

    JpaLoanRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Loan> findAll() {
        List<LoanRecord> records = entityManager.createQuery(
                "select distinct l from LoanRecord l left join fetch l.installmentDueDates order by l.lenderName",
                LoanRecord.class).getResultList();
        entityManager.createQuery("select distinct l from LoanRecord l left join fetch l.payments",
                LoanRecord.class).getResultList();
        return records.stream().map(LoanRecord::toDomain).toList();
    }

    @Override
    public Optional<Loan> findById(LoanId id) {
        return Optional.ofNullable(entityManager.find(LoanRecord.class, id.value())).map(LoanRecord::toDomain);
    }

    @Override
    public Optional<Loan> findForUpdate(LoanId id) {
        return Optional.ofNullable(entityManager.find(LoanRecord.class, id.value(), LockModeType.PESSIMISTIC_WRITE))
                .map(LoanRecord::toDomain);
    }

    @Override
    public void add(Loan loan) {
        entityManager.persist(new LoanRecord(loan));
    }

    @Override
    public void save(Loan loan) {
        LoanRecord record = entityManager.find(LoanRecord.class, loan.loanId().value());
        if (record == null) {
            throw new IllegalStateException("Loan was never added");
        }
        record.update(loan);
    }
}
