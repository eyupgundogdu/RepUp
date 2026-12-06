package com.repup.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Puts a pending one-time pop-up message (Toasts) into every page's model as "toast". */
@ControllerAdvice
public class ToastAdvice {

    @ModelAttribute("toast")
    public String toast(HttpServletRequest request) {
        return Toasts.take(request);
    }
}
