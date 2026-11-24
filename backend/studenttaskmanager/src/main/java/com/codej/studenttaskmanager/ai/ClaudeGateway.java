package com.codej.studenttaskmanager.ai;

/** The single seam through which the application talks to Claude. */
public interface ClaudeGateway {

    boolean isEnabled();

    /**
     * Sends a prompt and returns Claude's structured answer.
     *
     * @throws AiUnavailableException on any failure (disabled, missing key, timeout, API error, refusal,
     *                                unparseable output)
     */
    <T> T complete(String systemPrompt, String userPrompt, Class<T> responseType);
}
