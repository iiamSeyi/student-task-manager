package com.codej.studenttaskmanager.reminder;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.codej.studenttaskmanager.config.MailProperties;

/** Sends through Brevo's HTTPS API, because Render's free plan blocks the SMTP ports. */
@Component
public class BrevoEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(BrevoEmailSender.class);

    private final MailProperties props;
    private final RestClient http;

    public BrevoEmailSender(MailProperties props) {
        this.props = props;
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(factory).build();
        log.info(isEnabled() ? "Email enabled" : "Email disabled: BREVO_API_KEY or MAIL_SENDER is not set");
    }

    @Override
    public boolean isEnabled() {
        return hasText(props.apiKey()) && hasText(props.sender());
    }

    @Override
    public boolean send(String to, EmailContent content) {
        try {
            http.post().uri(props.apiUrl())
                    .header("api-key", props.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "sender", Map.of("name", "Student Tasks", "email", props.sender()),
                            "to", List.of(Map.of("email", to)),
                            "subject", content.subject(),
                            "htmlContent", content.html(),
                            "textContent", content.text()))
                    .retrieve().toBodilessEntity();
            return true;
        } catch (RestClientResponseException e) {
            String body = e.getResponseBodyAsString();
            log.warn("Email rejected: HTTP {} {}", e.getStatusCode().value(),
                    body.substring(0, Math.min(300, body.length())));
        } catch (RestClientException e) {
            log.warn("Email not sent: {}", e.getClass().getSimpleName());
        }
        return false;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
