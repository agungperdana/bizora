package com.adp.bizora.security.infrastructure.persistence;

import com.adp.bizora.security.domain.User;
import com.adp.bizora.security.domain.UserId;
import com.adp.bizora.security.domain.UserName;
import com.adp.bizora.security.domain.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaUserRepository implements UserRepository {
    private final EntityManager entityManager;

    JpaUserRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<User> findById(UserId userId) {
        return Optional.ofNullable(entityManager.find(UserRecord.class, userId.value())).map(UserRecord::toDomain);
    }

    @Override
    public Optional<User> findByUserName(UserName userName) {
        return entityManager.createQuery("select u from UserRecord u where u.userName = :name", UserRecord.class)
                .setParameter("name", userName.value())
                .getResultStream().findFirst().map(UserRecord::toDomain);
    }

    @Override
    public List<User> findAll() {
        return entityManager.createQuery(
                        "select distinct u from UserRecord u left join fetch u.roles order by u.userName",
                        UserRecord.class)
                .getResultList().stream().map(UserRecord::toDomain).toList();
    }

    @Override
    public void add(User user) {
        entityManager.persist(new UserRecord(user));
    }

    @Override
    public void save(User user) {
        UserRecord record = entityManager.find(UserRecord.class, user.userId().value());
        if (record == null) {
            throw new IllegalStateException("User was never added");
        }
        record.update(user);
    }

    @Override
    public void remove(UserId userId) {
        entityManager.remove(entityManager.find(UserRecord.class, userId.value()));
    }
}
