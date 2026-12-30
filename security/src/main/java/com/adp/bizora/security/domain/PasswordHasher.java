package com.adp.bizora.security.domain;

/** Hashes and checks passwords. Implemented outside the domain. */
public interface PasswordHasher {

    String hash(String plainPassword);

    boolean matches(String plainPassword, String hash);
}
