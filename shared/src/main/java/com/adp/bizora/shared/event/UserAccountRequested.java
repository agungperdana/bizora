package com.adp.bizora.shared.event;

/** A module asks for a user account with this user name to exist. */
public record UserAccountRequested(String userName) {
}
