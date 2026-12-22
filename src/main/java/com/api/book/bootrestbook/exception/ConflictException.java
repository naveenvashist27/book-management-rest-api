package com.api.book.bootrestbook.exception;

/** Thrown when a request conflicts with the current state, for example a duplicate ISBN. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
