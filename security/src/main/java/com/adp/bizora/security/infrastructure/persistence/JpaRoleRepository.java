package com.adp.bizora.security.infrastructure.persistence;

import com.adp.bizora.security.domain.Role;
import com.adp.bizora.security.domain.RoleId;
import com.adp.bizora.security.domain.RoleName;
import com.adp.bizora.security.domain.RoleRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaRoleRepository implements RoleRepository {
    private final EntityManager entityManager;

    JpaRoleRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<Role> findById(RoleId roleId) {
        return Optional.ofNullable(entityManager.find(RoleRecord.class, roleId.value())).map(RoleRecord::toDomain);
    }

    @Override
    public Optional<Role> findByName(RoleName name) {
        return entityManager.createQuery("select r from RoleRecord r where r.name = :name", RoleRecord.class)
                .setParameter("name", name.value())
                .getResultStream().findFirst().map(RoleRecord::toDomain);
    }

    @Override
    public List<Role> findAll() {
        return entityManager.createQuery("select r from RoleRecord r order by r.name", RoleRecord.class)
                .getResultList().stream().map(RoleRecord::toDomain).toList();
    }

    @Override
    public void add(Role role) {
        entityManager.persist(new RoleRecord(role));
    }

    @Override
    public void save(Role role) {
        RoleRecord record = entityManager.find(RoleRecord.class, role.roleId().value());
        if (record == null) {
            throw new IllegalStateException("Role was never added");
        }
        record.update(role);
    }
}
