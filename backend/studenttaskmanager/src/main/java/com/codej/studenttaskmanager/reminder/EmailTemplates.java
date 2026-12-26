package com.codej.studenttaskmanager.reminder;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import com.codej.studenttaskmanager.config.MailProperties;
import com.codej.studenttaskmanager.reminder.EmailLinks.Action;
import com.codej.studenttaskmanager.task.Task;

@Component
public class EmailTemplates {

    private static final int MAX_TASKS_PER_GROUP = 20;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US);

    private final EmailLinks links;
    private final String appUrl;

    public EmailTemplates(EmailLinks links, MailProperties props) {
        this.links = links;
        this.appUrl = props.appUrl().replaceAll("/+$", "");
    }

    /** Has no user-written text: it goes to an address that has not been proven to belong to the user. */
    public EmailContent confirmation(String userId) {
        String url = linkUrl(Action.CONFIRM, userId);
        return new EmailContent("Confirm your Student Tasks morning email",
                page("<p>Someone, hopefully you, asked Student Tasks to send a morning email to this address.</p>"
                        + "<p><a href=\"" + url + "\">Confirm the morning email</a></p>"
                        + "<p>The link works for 24 hours. If this wasn't you, ignore this email and nothing else"
                        + " will be sent.</p>"),
                "Someone, hopefully you, asked Student Tasks to send a morning email to this address.\n\n"
                        + "Confirm: " + url + "\n\nThe link works for 24 hours. If this wasn't you, ignore this"
                        + " email and nothing else will be sent.\n");
    }

    public EmailContent passwordReset(String subject) {
        String url = appUrl + "/reset-password?token=" + links.create(Action.RESET_PASSWORD, subject);
        String note = "The link works once, for one hour. If this wasn't you, ignore this email and your"
                + " password stays the same.";
        return new EmailContent("Reset your Student Tasks password",
                page("<p>Someone, hopefully you, asked to reset the password for this Student Tasks account.</p>"
                        + "<p><a href=\"" + url + "\">Choose a new password</a></p><p>" + note + "</p>"),
                "Someone, hopefully you, asked to reset the password for this Student Tasks account.\n\n"
                        + "Choose a new password: " + url + "\n\n" + note + "\n");
    }

    public EmailContent digest(String userId, Digest digest) {
        StringBuilder html = new StringBuilder();
        StringBuilder text = new StringBuilder();
        append(html, text, "Overdue", digest.overdue(), true);
        append(html, text, "Due today", digest.today(), false);
        append(html, text, "Due tomorrow", digest.tomorrow(), false);
        String off = linkUrl(Action.UNSUBSCRIBE, userId);
        html.append("<p><a href=\"").append(appUrl).append("/dashboard\">Open your dashboard</a></p>")
                .append("<p style=\"color:#6b7280;font-size:13px\"><a href=\"").append(off)
                .append("\">Stop the morning email</a></p>");
        text.append("Dashboard: ").append(appUrl).append("/dashboard\nStop the morning email: ")
                .append(off).append('\n');
        return new EmailContent(subject(digest), page(html.toString()), text.toString());
    }

    private static String subject(Digest digest) {
        if (!digest.today().isEmpty()) {
            return count(digest.today()) + " due today";
        }
        return digest.tomorrow().isEmpty()
                ? count(digest.overdue()) + " overdue"
                : count(digest.tomorrow()) + " due tomorrow";
    }

    private static String count(List<Task> tasks) {
        return tasks.size() + (tasks.size() == 1 ? " task" : " tasks");
    }

    private static void append(StringBuilder html, StringBuilder text, String heading, List<Task> tasks,
            boolean showDate) {
        if (tasks.isEmpty()) {
            return;
        }
        html.append("<h2 style=\"font-size:16px;margin:20px 0 8px\">").append(heading).append("</h2><ul>");
        text.append(heading).append('\n');
        for (Task task : tasks.subList(0, Math.min(MAX_TASKS_PER_GROUP, tasks.size()))) {
            String line = task.getTitle()
                    + (task.getCourse() == null || task.getCourse().isBlank() ? "" : " (" + task.getCourse() + ")")
                    + (showDate ? ", was due " + format(task.getDueDate()) : "");
            html.append("<li>").append(HtmlUtils.htmlEscape(line)).append("</li>");
            text.append("- ").append(line).append('\n');
        }
        int more = tasks.size() - MAX_TASKS_PER_GROUP;
        if (more > 0) {
            html.append("<li>and ").append(more).append(" more</li>");
            text.append("- and ").append(more).append(" more\n");
        }
        html.append("</ul>");
        text.append('\n');
    }

    private static String format(LocalDate date) {
        return DAY.format(date);
    }

    private String linkUrl(Action action, String userId) {
        return appUrl + "/email?token=" + links.create(action, userId);
    }

    private static String page(String body) {
        return "<div style=\"font-family:Arial,sans-serif;font-size:15px;line-height:1.5;color:#111827;"
                + "max-width:560px\">" + body + "</div>";
    }
}
