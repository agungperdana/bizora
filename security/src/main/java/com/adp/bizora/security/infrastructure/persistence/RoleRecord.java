package com.adp.bizora.security.infrastructure.persistence;

import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.security.domain.Role;
import com.adp.bizora.security.domain.RoleId;
import com.adp.bizora.security.domain.RoleName;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "bizora_security_role")
class RoleRecord {
    @Id
    private UUID id;
    @Column(nullable = false, unique = true, length = 50)
    private String name;
    @Version
    @Column(nullable = false)
    private long version;

    @ElementCollection
    @CollectionTable(name = "bizora_security_role_permission", joinColumns = @JoinColumn(name = "role_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false, length = 50)
    private Set<Permission> permissions = new HashSet<>();

    protected RoleRecord() {
    }

    RoleRecord(Role role) {
        id = role.roleId().value();
        name = role.name().value();
        update(role);
    }

    Role toDomain() {
        return Role.restore(new RoleId(id), new RoleName(name), permissions);
    }

    void update(Role role) {
        // The built-in role's permissions come from the code, so they are not stored.
        if (!role.isBuiltIn()) {
            permissions.retainAll(role.permissions());
            permissions.addAll(role.permissions());
        }
    }
}
