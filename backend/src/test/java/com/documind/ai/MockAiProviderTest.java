package com.documind.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class MockAiProviderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MockAiProvider mockAiProvider = new MockAiProvider(objectMapper, MockScenario.NORMAL);

    @Test
    void generate_QNA프롬프트면_첫번째Chunk의_앞30자를_인용한다() throws Exception {
        // given
        String firstText = "연차 휴가는 입사 1년 후부터 15일이 부여되며 사용 기한은 1년이다.";
        String prompt = PromptMarkers.TASK_QNA + "\n질문: 연차는 며칠인가?\n"
                + PromptMarkers.chunkStart(7) + "\n" + firstText + "\n" + PromptMarkers.CHUNK_END + "\n"
                + PromptMarkers.chunkStart(9) + "\n다른 조각\n" + PromptMarkers.CHUNK_END;

        // when
        JsonNode result = objectMapper.readTree(mockAiProvider.generate(prompt));

        // then
        assertThat(result.get("answerable").asBoolean()).isTrue();
        assertThat(result.get("answer").asText()).startsWith("[Mock]");
        JsonNode evidence = result.get("evidence").get(0);
        assertThat(evidence.get("chunkId").asLong()).isEqualTo(7L);
        assertThat(evidence.get("quote").asText()).isEqualTo(firstText.substring(0, 30));
        assertThat(firstText).contains(evidence.get("quote").asText());
    }

    @Test
    void generate_QNA프롬프트에_Chunk가없으면_answerable_false() throws Exception {
        // given
        String prompt = PromptMarkers.TASK_QNA + "\n질문: 아무거나";

        // when
        JsonNode result = objectMapper.readTree(mockAiProvider.generate(prompt));

        // then
        assertThat(result.get("answerable").asBoolean()).isFalse();
        assertThat(result.get("evidence")).isEmpty();
    }

    @Test
    void generate_SUMMARY프롬프트면_요약과_키워드5개이하를_돌려준다() throws Exception {
        // given
        String body = "출장 규정 출장비 정산 출장 신청 절차와 출장 보고서 제출 기한을 정한다. 정산 기한은 7일이다.";
        String prompt = PromptMarkers.TASK_SUMMARY + "\n" + PromptMarkers.TEXT_START + "\n" + body + "\n"
                + PromptMarkers.TEXT_END;

        // when
        JsonNode result = objectMapper.readTree(mockAiProvider.generate(prompt));

        // then
        assertThat(result.get("summary").asText()).startsWith("[Mock] 출장 규정");
        assertThat(result.get("keywords").size()).isBetween(1, MockAiProvider.KEYWORD_COUNT);
        assertThat(result.get("keywords").get(0).asText()).isEqualTo("출장");
    }

    @Test
    void generate_표식없는프롬프트면_AiProviderException() {
        assertThatThrownBy(() -> mockAiProvider.generate("그냥 문장"))
                .isInstanceOf(AiProviderException.class);
    }
}
