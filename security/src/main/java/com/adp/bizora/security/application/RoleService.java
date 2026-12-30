package com.adp.bizora.security.application;

import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.security.domain.Role;
import com.adp.bizora.security.domain.RoleId;
import com.adp.bizora.security.domain.RoleName;
import com.adp.bizora.security.domain.RoleRepository;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class RoleService {
    private final RoleRepository repository;

    public RoleService(RoleRepository repository) {
        this.repository = repository;
    }

    @RolesAllowed({"ROLE_VIEW", "USER_VIEW"})
    public List<Role> roles() {
        return repository.findAll();
    }

    @Transactional
    @RolesAllowed("ROLE_CREATE")
    public Role create(String name, Set<Permission> permissions) {
        RoleName roleName = new RoleName(name);
        if (repository.findByName(roleName).isPresent()) {
            throw new IllegalArgumentException("Role " + roleName.value() + " already exists");
        }
        Role role = Role.create(new RoleId(UUID.randomUUID()), roleName);
        permissions.forEach(role::grant);
        repository.add(role);
        return role;
    }

    @Transactional
    @RolesAllowed("ROLE_UPDATE")
    public void setPermissions(UUID id, Set<Permission> permissions) {
        Role role = repository.findById(new RoleId(id))
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        role.permissions().stream().filter(permission -> !permissions.contains(permission))
                .forEach(role::revoke);
        permissions.forEach(role::grant);
        repository.save(role);
    }
}
