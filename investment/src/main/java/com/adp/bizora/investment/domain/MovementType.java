package com.adp.bizora.investment.domain;

/**
 * Money moving in or out of an investment after it was opened.
 */
public enum MovementType {
    /** More money added to the investment. */
    TOP_UP,
    /** Money taken back out of the investment. */
    WITHDRAWAL
}
