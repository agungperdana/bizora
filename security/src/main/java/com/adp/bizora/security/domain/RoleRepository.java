package com.adp.bizora.security.domain;

import java.util.List;
import java.util.Optional;

public interface RoleRepository {

    Optional<Role> findById(RoleId roleId);

    Optional<Role> findByName(RoleName name);

    List<Role> findAll();

    void add(Role role);

    void save(Role role);
}
