package com.adp.bizora.investment.application;

import java.util.Optional;

/** The user account making the request, supplied by the application that runs this module. */
public interface CurrentAccount {
    Optional<String> accountName();
}
