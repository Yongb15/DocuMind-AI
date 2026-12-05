package com.documind.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

/**
 * application.yml의 documind.* 설정값.
 * 청크 길이·검색 개수 같은 수치는 "제안" 상태(DECISIONS)라 코드에 박지 않고 설정으로 분리한다.
 */
@Validated
@ConfigurationProperties(prefix = "documind")
public record DocuMindProperties(
        @Valid @NotNull Upload upload,
        @Valid @NotNull Chunk chunk,
        @Valid @NotNull Search search,
        @Valid @NotNull Summary summary,
        @Valid @NotNull Ai ai) {

    /** D-21: 업로드 최대 크기. */
    public record Upload(@NotNull DataSize maxFileSize) {
    }

    /** D-22: 청크 최대 길이. */
    public record Chunk(@Positive int maxLength) {
    }

    /** D-30: Q&A 근거 검색 개수. */
    public record Search(@Positive int topK) {
    }

    /** D-43: 요약 입력으로 사용할 최대 글자 수. */
    public record Summary(@Positive int maxInputLength) {
    }

    /**
     * D-51: AI 제공자 설정. model은 D-50 확정 전까지 비어 있을 수 있다.
     * mockScenario는 provider=mock일 때만 쓰며 QA 예외 시나리오 재현용이다 (D-79).
     */
    public record Ai(
            @NotBlank String provider,
            String model,
            @NotBlank String baseUrl,
            @NotNull Duration timeout,
            String mockScenario) {
    }
}
