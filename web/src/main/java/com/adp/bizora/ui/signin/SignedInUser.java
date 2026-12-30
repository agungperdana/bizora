package com.adp.bizora.ui.signin;

import com.adp.bizora.security.domain.Permission;

/** Who is using Bizora. The UI depends on this, not on the security framework behind it. */
public interface SignedInUser {

    String name();

    boolean may(Permission permission);

    /** Whether the user has the INVESTOR role. */
    boolean isInvestor();

    void signOut();
}
