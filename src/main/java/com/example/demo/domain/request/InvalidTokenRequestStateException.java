package com.example.demo.domain.request;

public class InvalidTokenRequestStateException extends RuntimeException {
    public InvalidTokenRequestStateException(String message) {
        super(message);
    }
}
