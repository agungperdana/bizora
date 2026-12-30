package com.adp.bizora.shared.event;

import java.util.Set;

/** Asks for the accounts of the named users to be disabled, enabled again or removed. */
public record UserAccountStateRequested(Set<String> userNames, State state) {

    public enum State {
        DISABLED, ENABLED, REMOVED
    }

    public UserAccountStateRequested {
        userNames = Set.copyOf(userNames);
    }
}
