package com.adp.bizora.investment.domain;

/**
 * The kind of line a phone number belongs to.
 */
public enum PhoneType {
    MOBILE("Mobile"),
    LANDLINE("Landline"),
    /** Any other kind, such as a VoIP number, or a number that could be either mobile or landline. */
    OTHER("Phone");

    private final String label;

    PhoneType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
