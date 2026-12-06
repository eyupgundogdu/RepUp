package com.repup.service;

/** Thrown when someone registers with an email that already has an account. */
public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException() {
        super("Email already registered");
    }
}
