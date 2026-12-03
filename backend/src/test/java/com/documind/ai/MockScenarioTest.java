package com.documind.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.documind.exception.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

/** D-79 Mock 시나리오 10종이 의도한 "틀린 응답"을 내는지 확인한다. */
class MockScenarioTest {

    private static final String QNA_PROMPT = PromptMarkers.TASK_QNA + "\n"
            + PromptMarkers.chunkStart(7) + "\n연차 휴가는 1년 이상 근무한 직원에게 15일을 부여한다.\n" + PromptMarkers.CHUNK_END + "\n"
            + PromptMarkers.chunkStart(8) + "\n이월은 최대 5일까지 가능하다.\n" + PromptMarkers.CHUNK_END + "\n";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void fromConfig_설정값을_시나리오로바꾸고_비어있으면normal_모르는값은_예외() {
        assertThat(MockScenario.fromConfig("partial-forged")).isEqualTo(MockScenario.PARTIAL_FORGED);
        assertThat(MockScenario.fromConfig(" Broken-JSON ")).isEqualTo(MockScenario.BROKEN_JSON);
        assertThat(MockScenario.fromConfig(null)).isEqualTo(MockScenario.NORMAL);
        assertThat(MockScenario.fromConfig("")).isEqualTo(MockScenario.NORMAL);
        assertThatThrownBy(() -> MockScenario.fromConfig("forged")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 위조시나리오는_각각_다른방식으로_근거를_위조한다() throws Exception {
        JsonNode forgedId = run(MockScenario.FORGED_CHUNK_ID).get("evidence").get(0);
        assertThat(forgedId.get("chunkId").asLong()).isEqualTo(MockAiProvider.FORGED_CHUNK_ID);

        JsonNode forgedQuote = run(MockScenario.QUOTE_NOT_IN_SOURCE).get("evidence").get(0);
        assertThat(forgedQuote.get("chunkId").asLong()).isEqualTo(7L);
        assertThat(forgedQuote.get("quote").asText()).isEqualTo(MockAiProvider.FORGED_QUOTE);

        JsonNode partial = run(MockScenario.PARTIAL_FORGED).get("evidence");
        assertThat(partial).hasSize(2);
        assertThat(partial.get(0).get("quote").asText()).startsWith("연차 휴가는");
        assertThat(partial.get(1).get("quote").asText()).isEqualTo(MockAiProvider.FORGED_QUOTE);
    }

    @Test
    void 답변불가와_빈근거_시나리오() throws Exception {
        JsonNode notAnswerable = run(MockScenario.NOT_ANSWERABLE);
        assertThat(notAnswerable.get("answerable").asBoolean()).isFalse();

        JsonNode emptyEvidence = run(MockScenario.EMPTY_EVIDENCE);
        assertThat(emptyEvidence.get("answerable").asBoolean()).isTrue();
        assertThat(emptyEvidence.get("evidence")).isEmpty();
    }

    @Test
    void 깨진JSON_예외_시간초과_시나리오() {
        MockAiProvider broken = new MockAiProvider(objectMapper, MockScenario.BROKEN_JSON);
        assertThatThrownBy(() -> objectMapper.readTree(broken.generate(QNA_PROMPT)))
                .isInstanceOf(com.fasterxml.jackson.core.JsonProcessingException.class);

        assertThatThrownBy(() -> new MockAiProvider(objectMapper, MockScenario.EXCEPTION).generate(QNA_PROMPT))
                .isInstanceOf(AiProviderException.class)
                .extracting(exception -> ((AiProviderException) exception).getErrorCode())
                .isEqualTo(ErrorCode.AI_ERROR);
        assertThatThrownBy(() -> new MockAiProvider(objectMapper, MockScenario.TIMEOUT).generate(QNA_PROMPT))
                .extracting(exception -> ((AiProviderException) exception).getErrorCode())
                .isEqualTo(ErrorCode.AI_TIMEOUT);
    }

    @Test
    void summary_unknown_keyword는_원문에없는_키워드를_추가한다() throws Exception {
        MockAiProvider provider = new MockAiProvider(objectMapper, MockScenario.SUMMARY_UNKNOWN_KEYWORD);
        String prompt = PromptMarkers.TASK_SUMMARY + "\n" + PromptMarkers.TEXT_START + "\n출장 규정 출장비\n"
                + PromptMarkers.TEXT_END;

        JsonNode keywords = objectMapper.readTree(provider.generate(prompt)).get("keywords");

        assertThat(keywords.toString()).contains(MockAiProvider.UNKNOWN_KEYWORD);
    }

    @Test
    void lastPrompt는_마지막프롬프트를_기록하고_reset하면_null() {
        MockAiProvider provider = new MockAiProvider(objectMapper, MockScenario.NORMAL);
        assertThat(provider.lastPrompt()).isNull();

        provider.generate(QNA_PROMPT);
        assertThat(provider.lastPrompt()).isEqualTo(QNA_PROMPT);

        provider.resetForTest(MockScenario.EXCEPTION);
        assertThat(provider.lastPrompt()).isNull();
        assertThat(provider.scenario()).isEqualTo(MockScenario.EXCEPTION);
    }

    private JsonNode run(MockScenario scenario) throws Exception {
        return objectMapper.readTree(new MockAiProvider(objectMapper, scenario).generate(QNA_PROMPT));
    }
}
