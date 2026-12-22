package com.api.book.bootrestbook.security;

public final class Roles {

    /** Full access, including deletes. */
    public static final String ADMIN = "ADMIN";

    /** Can create and update books and authors. */
    public static final String LIBRARIAN = "LIBRARIAN";

    private Roles() {
    }
}
