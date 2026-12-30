package com.adp.bizora.security.domain;

public enum UserStatus {
    ACTIVE,
    /** Too many wrong passwords. */
    LOCKED,
    /** Switched off by an administrator. */
    DISABLED
}
