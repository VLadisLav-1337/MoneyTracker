package com.finance;

public class SessionManager {
    private static User currentUser = null; // null = гість

    public static void loginAs(User user) {
        currentUser = user;
    }

    public static void logout() {
        currentUser = null;
    }

    public static boolean isGuest() {
        return currentUser == null;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static Integer getCurrentUserId() {
        return currentUser != null ? currentUser.getId() : null;
    }
}