package com.adp.bizora.investment;

/**
 * Details for a new investor. Only the name is required.
 */
public record NewInvestor(String name, String phone, String email, String note) {
}
