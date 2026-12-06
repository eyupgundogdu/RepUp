package com.repup.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

/**
 * Hands a pending one-time pop-up message (Toasts) to the page that is actually shown.
 * It runs after the controller, so a redirect (e.g. dashboard → onboarding right after sign-up)
 * does not use the message up; the page at the end of the redirects gets it.
 */
public class ToastInterceptor implements HandlerInterceptor {

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
                           ModelAndView modelAndView) {
        if (modelAndView == null || modelAndView.getViewName() == null
                || modelAndView.getViewName().startsWith("redirect:")) {
            return;
        }
        String toast = Toasts.take(request);
        if (toast != null) {
            modelAndView.addObject("toast", toast);
        }
    }
}
