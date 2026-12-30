package com.adp.bizora.investment.infrastructure.persistence;

import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentRequest;
import com.adp.bizora.investment.domain.InvestmentRequestRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class JpaInvestmentRequestRepository implements InvestmentRequestRepository {
    private final EntityManager entityManager;

    JpaInvestmentRequestRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<InvestmentRequest> findAll() {
        return entityManager.createQuery("select r from InvestmentRequestRecord r order by r.requestedAt desc",
                        InvestmentRequestRecord.class)
                .getResultList().stream().map(InvestmentRequestRecord::toDomain).toList();
    }

    @Override
    public List<InvestmentRequest> findByInvestment(InvestmentId investmentId) {
        return entityManager.createQuery("select r from InvestmentRequestRecord r "
                        + "where r.investmentId = :investmentId order by r.requestedAt desc",
                        InvestmentRequestRecord.class)
                .setParameter("investmentId", investmentId.value())
                .getResultList().stream().map(InvestmentRequestRecord::toDomain).toList();
    }

    @Override
    public Optional<InvestmentRequest> findForUpdate(UUID id) {
        return Optional.ofNullable(entityManager.find(InvestmentRequestRecord.class, id,
                        LockModeType.PESSIMISTIC_WRITE))
                .map(InvestmentRequestRecord::toDomain);
    }

    @Override
    public long countPending() {
        return entityManager.createQuery(
                        "select count(r) from InvestmentRequestRecord r where r.status = :status", Long.class)
                .setParameter("status", InvestmentRequest.Status.PENDING)
                .getSingleResult();
    }

    @Override
    public void add(InvestmentRequest request) {
        entityManager.persist(new InvestmentRequestRecord(request));
    }

    @Override
    public void save(InvestmentRequest request) {
        InvestmentRequestRecord record = entityManager.find(InvestmentRequestRecord.class, request.id());
        if (record == null) {
            throw new IllegalStateException("Request was never added");
        }
        record.update(request);
    }
}
