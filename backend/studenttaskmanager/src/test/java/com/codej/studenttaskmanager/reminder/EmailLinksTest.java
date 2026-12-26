package com.codej.studenttaskmanager.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.codej.studenttaskmanager.config.JwtProperties;
import com.codej.studenttaskmanager.reminder.EmailLinks.Action;
import com.codej.studenttaskmanager.reminder.EmailLinks.Link;

class EmailLinksTest {

    private static final Instant NOW = Instant.parse("2026-12-26T12:00:00Z");
    private static final String SECRET = "0123456789012345678901234567890123456789";

    private static EmailLinks at(Instant now, String secret) {
        return new EmailLinks(new JwtProperties(secret, null), Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void linkRoundTrips() {
        EmailLinks links = at(NOW, SECRET);
        assertThat(links.read(links.create(Action.CONFIRM, "u1"))).contains(new Link(Action.CONFIRM, "u1"));
        assertThat(links.read(links.create(Action.UNSUBSCRIBE, "u1")))
                .contains(new Link(Action.UNSUBSCRIBE, "u1"));
    }

    @Test
    void confirmationExpiresAfterADayButUnsubscribeStillWorks() {
        EmailLinks links = at(NOW, SECRET);
        EmailLinks later = at(NOW.plus(Duration.ofHours(24)), SECRET);
        assertThat(later.read(links.create(Action.CONFIRM, "u1"))).isEmpty();
        assertThat(later.read(links.create(Action.UNSUBSCRIBE, "u1"))).isPresent();
    }

    @Test
    void alteredForeignAndMalformedTokensAreRejected() {
        EmailLinks links = at(NOW, SECRET);
        String mine = links.create(Action.UNSUBSCRIBE, "u1");
        String other = links.create(Action.CONFIRM, "u2");
        String mixed = other.split("\\.")[0] + "." + mine.split("\\.")[1];
        assertThat(links.read(mixed)).isEmpty();
        assertThat(at(NOW, SECRET + "x").read(mine)).isEmpty();
        for (String bad : new String[] {"", ".", "a.b", "a.b.c", "%%%.%%%", mine + "x", mine.split("\\.")[0]}) {
            assertThat(links.read(bad)).as(bad).isEmpty();
        }
    }

    /** Emails already sent hold links in this exact format, so changing it would break them. */
    @Test
    void linksInOldEmailsKeepWorking() {
        assertThat(at(NOW, SECRET).read("VU5TVUJTQ1JJQkU6MTgyOTgyMjQwMDp1MQ"
                + ".EgZeQ18M2uSGhjdI4GoZCGn4wf5OcwcTEBRN8udxb4A")).contains(new Link(Action.UNSUBSCRIBE, "u1"));
    }
}
