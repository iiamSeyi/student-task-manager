package com.codej.studenttaskmanager.common;

/** The signed-in user typed the wrong current password. Not a 401: their session is still valid. */
public class InvalidPasswordException extends RuntimeException {

    public InvalidPasswordException() {
        super("Current password is incorrect");
    }
}
