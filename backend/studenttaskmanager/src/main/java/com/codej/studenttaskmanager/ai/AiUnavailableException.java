package com.codej.studenttaskmanager.ai;

/** Thrown when Claude cannot provide a usable answer (disabled, timeout, API error, refusal, bad output). */
public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(String message) {
        super(message);
    }

    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
