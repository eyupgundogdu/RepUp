package com.repup.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * One-time success messages ("You're logged in") shown as a small pop-up on the next page.
 * The text is kept in the session until a page is shown, then removed (see ToastInterceptor).
 * A session is used instead of a redirect parameter because Spring Security decides where to
 * send the user after login (the page they wanted, or the dashboard).
 */
public final class Toasts {

    static final String KEY = "repup.toast";

    private Toasts() {
    }

    public static void add(HttpServletRequest request, String message) {
        request.getSession().setAttribute(KEY, message);
    }

    /** Returns the message and removes it, so it shows only once. */
    static String take(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        Object message = session.getAttribute(KEY);
        session.removeAttribute(KEY);
        return message == null ? null : message.toString();
    }
}
