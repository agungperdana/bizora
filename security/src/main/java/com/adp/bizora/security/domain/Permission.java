package com.adp.bizora.security.domain;

/** What a user may do. Fixed in code because each one protects a specific action. */
public enum Permission {
    INVESTMENT_VIEW_ALL,
    INVESTMENT_VIEW_OWN,
    INVESTMENT_CREATE,
    INVESTMENT_UPDATE,
    INVESTMENT_REMOVE,
    INVESTMENT_ADD_MONEY,
    INVESTMENT_WITHDRAW,
    INVESTMENT_CLOSE,
    INVESTMENT_MANAGE_ACCOUNTS,
    INVESTMENT_RECORD_PROFIT,
    INVESTMENT_REQUEST_MANAGE,
    USER_VIEW,
    USER_CREATE,
    USER_UPDATE,
    USER_REMOVE,
    ROLE_VIEW,
    ROLE_CREATE,
    ROLE_UPDATE,
    ROLE_REMOVE
}
