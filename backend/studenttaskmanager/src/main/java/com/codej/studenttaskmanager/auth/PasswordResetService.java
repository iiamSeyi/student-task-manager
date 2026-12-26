package com.codej.studenttaskmanager.auth;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.codej.studenttaskmanager.common.ApiException;
import com.codej.studenttaskmanager.reminder.EmailLimiter;
import com.codej.studenttaskmanager.reminder.EmailLinks;
import com.codej.studenttaskmanager.reminder.EmailLinks.Action;
import com.codej.studenttaskmanager.reminder.EmailSender;
import com.codej.studenttaskmanager.reminder.EmailTemplates;
import com.codej.studenttaskmanager.user.User;
import com.codej.studenttaskmanager.user.UserRepository;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final EmailSender sender;
    private final EmailLimiter limiter;
    private final EmailLinks links;
    private final EmailTemplates templates;

    public PasswordResetService(UserRepository users, PasswordEncoder passwordEncoder, EmailSender sender,
            EmailLimiter limiter, EmailLinks links, EmailTemplates templates) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.sender = sender;
        this.limiter = limiter;
        this.links = links;
        this.templates = templates;
    }

    /** Never tells the caller whether the address has an account, so failures past that point are only logged. */
    public void request(String rawEmail) {
        if (!sender.isEnabled()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "email_unavailable",
                    "Email is not set up on this server.");
        }
        String email = AuthService.normalize(rawEmail);
        // Counted for every address, known or not, so reaching the limit reveals nothing either.
        if (!limiter.allowResetRequest(links.fingerprint(email))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
                    "Too many reset requests for this email today. Try again tomorrow.");
        }
        Optional<User> user = users.findByEmail(email);
        if (user.isEmpty()) {
            return;
        }
        if (!limiter.allowResetEmail()) {
            log.warn("Password reset email skipped: daily limit reached");
            return;
        }
        sender.send(email, templates.passwordReset(subject(user.get())));
    }

    public void reset(String token, String newPassword) {
        User user = links.read(token)
                .filter(link -> link.action() == Action.RESET_PASSWORD)
                .flatMap(link -> users.findById(link.subject().split(":", 2)[0])
                        .filter(found -> subject(found).equals(link.subject())))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "invalid_link",
                        "This link is invalid or has expired."));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
    }

    /** Tied to the current password, so changing it by any route cancels every earlier link. */
    private String subject(User user) {
        return user.getId() + ":" + links.fingerprint(user.getPasswordHash());
    }
}
