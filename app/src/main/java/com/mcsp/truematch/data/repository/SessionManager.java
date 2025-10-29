package com.mcsp.truematch.data.repository;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SessionManager {

    private static FirebaseUser loggedInUser = null;

    public static boolean isUserLoggedIn() {
        return loggedInUser != null;
    }

    public static FirebaseUser getLoggedInUser() {
        return loggedInUser;
    }

    public static void setLoggedInUser(FirebaseUser user) {
        loggedInUser = user;
    }

    public static void clearSession() {
        loggedInUser = null;
        FirebaseAuth.getInstance().signOut();
    }

}
