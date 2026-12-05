package com.documind.ai;

import java.util.Arrays;
import java.util.Locale;

/**
 * MockAiProvider 응답 시나리오 (D-79, QA TEST_PLAN 6절).
 * 실제 모델로는 "틀린 응답"을 재현할 수 없으므로 검증 장치(EvidenceVerifier)를 시험하기 위해 둔다.
 */
public enum MockScenario {
    NORMAL("normal"),
    NOT_ANSWERABLE("not-answerable"),
    FORGED_CHUNK_ID("forged-chunk-id"),
    QUOTE_NOT_IN_SOURCE("quote-not-in-source"),
    PARTIAL_FORGED("partial-forged"),
    EMPTY_EVIDENCE("empty-evidence"),
    BROKEN_JSON("broken-json"),
    EXCEPTION("exception"),
    TIMEOUT("timeout"),
    SUMMARY_UNKNOWN_KEYWORD("summary-unknown-keyword");

    private final String configValue;

    MockScenario(String configValue) {
        this.configValue = configValue;
    }

    public String getConfigValue() {
        return configValue;
    }

    /** 설정값(kebab-case)을 시나리오로 바꾼다. 비어 있으면 normal, 모르는 값이면 기동을 멈춰 오타를 바로 알린다. */
    public static MockScenario fromConfig(String value) {
        if (value == null || value.isBlank()) {
            return NORMAL;
        }
        String normalized = value.strip().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(scenario -> scenario.configValue.equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("알 수 없는 documind.ai.mock-scenario 값: " + value));
    }
}
