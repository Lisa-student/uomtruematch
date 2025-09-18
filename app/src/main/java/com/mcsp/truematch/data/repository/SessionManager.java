package com.mcsp.truematch.data.repository;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SessionManager {

    private static FirebaseUser loggedInUser = null;

    /**
     * Check if a user is logged in.
     */
    public static boolean isUserLoggedIn() {
        return loggedInUser != null;
    }

    /**
     * Get the currently logged in user (or null if not set).
     */
    public static FirebaseUser getLoggedInUser() {
        return loggedInUser;
    }

    /**
     * Set the logged in user (usually after successful login or register).
     */
    public static void setLoggedInUser(FirebaseUser user) {
        loggedInUser = user;
    }

    /**
     * Clear session (e.g., on logout).
     */
    public static void clearSession() {
        loggedInUser = null;
        FirebaseAuth.getInstance().signOut();
    }

}
