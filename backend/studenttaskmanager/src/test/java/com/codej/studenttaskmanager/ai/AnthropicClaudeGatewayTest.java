package com.codej.studenttaskmanager.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.codej.studenttaskmanager.config.AiProperties;
import com.codej.studenttaskmanager.priority.AiRankingResponse;

class AnthropicClaudeGatewayTest {

    @Test
    void disabledWhenFlagIsOff() {
        var gw = new AnthropicClaudeGateway(new AiProperties(false, "key", "m", 5, 20, 100));
        assertThat(gw.isEnabled()).isFalse();
    }

    @Test
    void disabledWhenKeyBlank() {
        assertThat(new AnthropicClaudeGateway(new AiProperties(true, "  ", "m", 5, 20, 100)).isEnabled()).isFalse();
        assertThat(new AnthropicClaudeGateway(new AiProperties(true, null, "m", 5, 20, 100)).isEnabled()).isFalse();
    }

    @Test
    void describeNeverForwardsExceptionMessage() {
        var generic = new IllegalStateException("SECRET-TITLE");
        assertThat(AnthropicClaudeGateway.describe(generic)).isEqualTo("IllegalStateException")
                .doesNotContain("SECRET-TITLE");

        var invalid = new com.anthropic.errors.AnthropicInvalidDataException("Error parsing JSON: SECRET-TITLE", null);
        assertThat(AnthropicClaudeGateway.describe(invalid)).isEqualTo("invalid model output");

        var io = new com.anthropic.errors.AnthropicIoException("SECRET-TITLE", null);
        assertThat(AnthropicClaudeGateway.describe(io)).doesNotContain("SECRET-TITLE");
    }

    @Test
    void completeThrowsWhenDisabled() {
        var gw = new AnthropicClaudeGateway(new AiProperties(false, "", "m", 5, 20, 100));
        assertThatThrownBy(() -> gw.complete("s", "u", AiRankingResponse.class))
                .isInstanceOf(AiUnavailableException.class);
    }
}
