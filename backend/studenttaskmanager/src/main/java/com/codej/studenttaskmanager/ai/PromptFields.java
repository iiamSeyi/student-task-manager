package com.codej.studenttaskmanager.ai;

import java.util.LinkedHashMap;
import java.util.Map;

import com.codej.studenttaskmanager.task.Task;

/** The only task fields ever sent to the model; the single place the minimal-fields rule lives. */
public final class PromptFields {

    static final int MAX_DESCRIPTION = 300;

    private PromptFields() {
    }

    /** id, title, course, description (at most 300 chars), dueDate (ISO or null) and priority label. */
    public static Map<String, Object> baseTask(Task t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("title", t.getTitle());
        m.put("course", t.getCourse());
        m.put("description", truncate(t.getDescription()));
        m.put("dueDate", t.getDueDate() == null ? null : t.getDueDate().toString());
        m.put("priority", t.getPriority() == null ? null : t.getPriority().label());
        return m;
    }

    private static String truncate(String d) {
        if (d == null) {
            return null;
        }
        return d.length() <= MAX_DESCRIPTION ? d : d.substring(0, MAX_DESCRIPTION);
    }
}
