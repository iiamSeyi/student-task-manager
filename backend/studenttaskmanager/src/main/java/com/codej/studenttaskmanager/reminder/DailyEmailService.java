package com.codej.studenttaskmanager.reminder;

import java.time.Clock;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.codej.studenttaskmanager.common.ApiException;
import com.codej.studenttaskmanager.reminder.EmailLinks.Action;
import com.codej.studenttaskmanager.reminder.EmailLinks.Link;
import com.codej.studenttaskmanager.task.TaskRepository;
import com.codej.studenttaskmanager.user.User;
import com.codej.studenttaskmanager.user.UserRepository;
import com.codej.studenttaskmanager.user.UserService;

@Service
public class DailyEmailService {

    private static final Logger log = LoggerFactory.getLogger(DailyEmailService.class);

    public record RunResult(int sent, int nothingDue, int failed) {
    }

    private final UserService userService;
    private final UserRepository users;
    private final TaskRepository tasks;
    private final EmailSender sender;
    private final EmailLimiter limiter;
    private final EmailLinks links;
    private final EmailTemplates templates;
    private final Clock clock;

    public DailyEmailService(UserService userService, UserRepository users, TaskRepository tasks,
            EmailSender sender, EmailLimiter limiter, EmailLinks links, EmailTemplates templates, Clock clock) {
        this.userService = userService;
        this.users = users;
        this.tasks = tasks;
        this.sender = sender;
        this.limiter = limiter;
        this.links = links;
        this.templates = templates;
        this.clock = clock;
    }

    /** Emails a confirmation link; the morning email starts only once that link is used. */
    public void requestConfirmation(String userId) {
        User user = userService.get(userId);
        if (user.isDailyEmail()) {
            return;
        }
        requireEnabled();
        if (!limiter.allowConfirmation(userId)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
                    "Too many confirmation emails today. Try again tomorrow.");
        }
        if (!sender.send(user.getEmail(), templates.confirmation(userId))) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "email_unavailable",
                    "The confirmation email could not be sent. Try again later.");
        }
    }

    public User turnOff(String userId) {
        User user = userService.get(userId);
        user.setDailyEmail(false);
        return users.save(user);
    }

    public Action useLink(String token) {
        Link link = links.read(token).orElseThrow(DailyEmailService::invalidLink);
        if (link.action() != Action.CONFIRM && link.action() != Action.UNSUBSCRIBE) {
            throw invalidLink();
        }
        User user = users.findById(link.subject()).orElseThrow(DailyEmailService::invalidLink);
        user.setDailyEmail(link.action() == Action.CONFIRM);
        users.save(user);
        return link.action();
    }

    /** Safe to repeat: each user is claimed for the day before sending, and released if sending fails. */
    public RunResult sendAll() {
        requireEnabled();
        LocalDate today = LocalDate.now(clock);
        int sent = 0;
        int nothingDue = 0;
        int failed = 0;
        for (User user : users.findByDailyEmailTrue()) {
            if (today.toString().equals(user.getLastDigestDay())) {
                continue;
            }
            Digest digest = Digest.of(tasks.findByOwnerIdAndCompletedFalse(user.getId()), today);
            if (digest.isEmpty()) {
                nothingDue++;
            } else if (users.claimDigest(user.getId(), today.toString()) == 0) {
                continue; // another run has it, or it was just turned off
            } else if (limiter.allowEmail()
                    && sender.send(user.getEmail(), templates.digest(user.getId(), digest))) {
                sent++;
            } else {
                users.releaseDigest(user.getId());
                failed++;
            }
        }
        log.info("Morning email: {} sent, {} with nothing due, {} failed", sent, nothingDue, failed);
        return new RunResult(sent, nothingDue, failed);
    }

    private void requireEnabled() {
        if (!sender.isEnabled()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "email_unavailable",
                    "Email is not set up on this server.");
        }
    }

    private static ApiException invalidLink() {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_link", "This link is invalid or has expired.");
    }
}
