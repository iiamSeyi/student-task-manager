package com.codej.studenttaskmanager.reminder;

public interface EmailSender {

    boolean isEnabled();

    /** Returns false if the email could not be handed to the provider. */
    boolean send(String to, EmailContent content);
}
