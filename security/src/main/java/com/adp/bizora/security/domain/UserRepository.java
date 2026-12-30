package com.adp.bizora.security.domain;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    Optional<User> findById(UserId userId);

    Optional<User> findByUserName(UserName userName);

    List<User> findAll();

    void add(User user);

    void save(User user);

    void remove(UserId userId);
}
