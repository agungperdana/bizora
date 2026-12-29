package com.adp.bizora.investment.infrastructure.persistence;

import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Stores investments with the standard Jakarta Persistence API. The provider (Hibernate) is chosen at runtime.
 */
@Repository
class JpaInvestmentRepository implements InvestmentRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void add(Investment investment) {
        entityManager.persist(investment);
    }

    @Override
    public Optional<Investment> find(InvestmentId id) {
        return Optional.ofNullable(entityManager.find(Investment.class, id));
    }

    @Override
    public Optional<Investment> findForUpdate(InvestmentId id) {
        return Optional.ofNullable(entityManager.find(Investment.class, id, LockModeType.PESSIMISTIC_WRITE));
    }

    @Override
    public List<Investment> findAll() {
        return entityManager.createQuery(
                        "select distinct i from Investment i left join fetch i.movements", Investment.class)
                .getResultList();
    }
}
