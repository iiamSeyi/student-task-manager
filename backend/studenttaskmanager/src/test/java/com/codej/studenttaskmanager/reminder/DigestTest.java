package com.codej.studenttaskmanager.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.codej.studenttaskmanager.config.JwtProperties;
import com.codej.studenttaskmanager.config.MailProperties;
import com.codej.studenttaskmanager.task.Task;

class DigestTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 26);

    static Task task(String title, LocalDate due) {
        return Task.builder().title(title).dueDate(due).hasReminder(true).reminderChannel("Email").build();
    }

    private final EmailTemplates templates = new EmailTemplates(
            new EmailLinks(new JwtProperties("0123456789012345678901234567890123456789", null),
                    Clock.systemUTC()),
            new MailProperties("u", "k", "s@example.test", "https://site.test/", "job", 250));

    @Test
    void groupsByDueDateAndIgnoresEverythingElse() {
        Digest d = Digest.of(List.of(task("later", TODAY.plusDays(2)), task("tomorrow", TODAY.plusDays(1)),
                task("today", TODAY), task("yesterday", TODAY.minusDays(1)), task("week", TODAY.minusDays(7)),
                task("forgotten", TODAY.minusDays(8)), task("undated", null)), TODAY);
        assertThat(d.overdue()).extracting(Task::getTitle).containsExactly("week", "yesterday");
        assertThat(d.today()).extracting(Task::getTitle).containsExactly("today");
        assertThat(d.tomorrow()).extracting(Task::getTitle).containsExactly("tomorrow");
    }

    @Test
    void onlyTasksWithAnEmailReminderCount() {
        Task off = task("off", TODAY);
        off.setHasReminder(false);
        Task text = task("text", TODAY);
        text.setReminderChannel("Text message");
        Task old = task("no channel", TODAY);
        old.setReminderChannel(null);
        assertThat(Digest.of(List.of(off, text, old), TODAY).today()).containsExactly(old);
        assertThat(Digest.of(List.of(off, text), TODAY).isEmpty()).isTrue();
    }

    @Test
    void emailEscapesTitlesAndLinksToTheSite() {
        EmailContent mail = templates.digest("u1", Digest.of(
                List.of(task("<script>x</script>", TODAY), task("b", TODAY)), TODAY));
        assertThat(mail.subject()).isEqualTo("2 tasks due today");
        assertThat(mail.html()).contains("&lt;script&gt;").doesNotContain("<script>");
        assertThat(mail.html()).contains("https://site.test/dashboard", "https://site.test/email?token=");
        assertThat(mail.text()).contains("Stop the morning email: https://site.test/email?token=");
    }

    @Test
    void subjectFallsBackToTomorrowThenOverdue() {
        assertThat(templates.digest("u", Digest.of(List.of(task("a", TODAY.plusDays(1)),
                task("b", TODAY.minusDays(1))), TODAY)).subject()).isEqualTo("1 task due tomorrow");
        EmailContent overdue = templates.digest("u", Digest.of(List.of(task("b", TODAY.minusDays(1))), TODAY));
        assertThat(overdue.subject()).isEqualTo("1 task overdue");
        assertThat(overdue.text()).contains("- b, was due Fri, Dec 25");
    }
}
