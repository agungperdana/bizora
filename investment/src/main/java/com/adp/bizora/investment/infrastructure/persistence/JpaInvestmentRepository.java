package com.adp.bizora.investment.infrastructure.persistence;

import com.adp.bizora.investment.domain.EmailAddress;
import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentRepository;
import com.adp.bizora.investment.domain.InvestorId;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaInvestmentRepository implements InvestmentRepository {
    private final EntityManager entityManager;

    JpaInvestmentRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Investment> findAll() {
        List<InvestmentRecord> records = entityManager.createQuery(
                "select distinct i from InvestmentRecord i left join fetch i.movements order by i.investorName",
                InvestmentRecord.class).getResultList();
        entityManager.createQuery("select distinct i from InvestmentRecord i left join fetch i.accounts",
                InvestmentRecord.class).getResultList();
        entityManager.createQuery("select distinct i from InvestmentRecord i left join fetch i.profits",
                InvestmentRecord.class).getResultList();
        return records.stream().map(InvestmentRecord::toDomain).toList();
    }

    @Override
    public Optional<Investment> findById(InvestmentId id) {
        return Optional.ofNullable(entityManager.find(InvestmentRecord.class, id.value()))
                .map(InvestmentRecord::toDomain);
    }

    @Override
    public Optional<Investment> findForUpdate(InvestmentId id) {
        return Optional.ofNullable(entityManager.find(InvestmentRecord.class, id.value(),
                        LockModeType.PESSIMISTIC_WRITE))
                .map(InvestmentRecord::toDomain);
    }

    @Override
    public boolean existsByInvestorId(InvestorId investorId) {
        return entityManager.createQuery(
                        "select count(i) from InvestmentRecord i where i.investorId = :investorId", Long.class)
                .setParameter("investorId", investorId.value())
                .getSingleResult() > 0;
    }

    @Override
    public boolean existsByEmail(EmailAddress email) {
        return entityManager.createQuery(
                        "select count(i) from InvestmentRecord i where i.email = :email", Long.class)
                .setParameter("email", email.value())
                .getSingleResult() > 0;
    }

    @Override
    public void add(Investment investment) {
        entityManager.persist(new InvestmentRecord(investment));
    }

    @Override
    public void save(Investment investment) {
        InvestmentRecord record = entityManager.find(InvestmentRecord.class, investment.investmentId().value());
        if (record == null) {
            throw new IllegalStateException("Investment was never added");
        }
        record.update(investment);
    }

    @Override
    public void remove(InvestmentId id) {
        entityManager.remove(entityManager.find(InvestmentRecord.class, id.value()));
    }
}
