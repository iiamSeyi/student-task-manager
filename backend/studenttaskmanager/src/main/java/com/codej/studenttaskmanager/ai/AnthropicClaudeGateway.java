package com.codej.studenttaskmanager.ai;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.StructuredOutputConfig;
import com.codej.studenttaskmanager.config.AiProperties;

@Component
public class AnthropicClaudeGateway implements ClaudeGateway {

    private static final Logger log = LoggerFactory.getLogger(AnthropicClaudeGateway.class);

    private final AiProperties props;
    private final AnthropicClient client;

    public AnthropicClaudeGateway(AiProperties props) {
        this.props = props;
        boolean enabled = props.enabled() && props.apiKey() != null && !props.apiKey().isBlank();
        if (enabled) {
            this.client = AnthropicOkHttpClient.builder()
                    .apiKey(props.apiKey())
                    .timeout(Duration.ofSeconds(props.timeoutSeconds()))
                    .maxRetries(0)
                    .build();
            log.info("AI enabled with model {}", props.model());
        } else {
            this.client = null;
            if (!props.enabled()) {
                log.info("AI disabled by configuration (taskmanager.ai.enabled=false)");
            } else {
                log.info("AI disabled: no ANTHROPIC_API_KEY");
            }
        }
    }

    @Override
    public boolean isEnabled() {
        return client != null;
    }

    @Override
    public <T> T complete(String systemPrompt, String userPrompt, Class<T> responseType) {
        if (client == null) {
            throw new AiUnavailableException("AI is disabled");
        }
        try {
            StructuredMessageCreateParams<T> params = MessageCreateParams.builder()
                    .model(props.model())
                    .maxTokens(16000L)
                    .system(systemPrompt)
                    .addUserMessage(userPrompt)
                    .outputConfig(StructuredOutputConfig.<T>builder()
                            .effort(OutputConfig.Effort.LOW)
                            .format(responseType)
                            .build())
                    .putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
                    .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"))
                    .build();

            StructuredMessage<T> message = client.messages().create(params);

            if (message.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
                throw new AiUnavailableException("Claude refused the request");
            }
            return message.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(typed -> typed.text())
                    .findFirst()
                    .orElseThrow(() -> new AiUnavailableException("Claude returned no parseable output"));
        } catch (AiUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AiUnavailableException(describe(e), e);
        }
    }

    /** Fixed reason by exception class; never forwards exception messages (they can echo model output). */
    static String describe(RuntimeException e) {
        if (e instanceof AnthropicInvalidDataException) {
            return "invalid model output";
        }
        if (e instanceof AnthropicServiceException service) {
            return "api error " + service.statusCode();
        }
        if (e instanceof AnthropicIoException) {
            return "network or timeout error";
        }
        return e.getClass().getSimpleName();
    }
}
