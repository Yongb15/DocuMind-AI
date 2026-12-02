package com.documind.ai;

import com.documind.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 개발·테스트용 AI 대체 구현 (D-12). 모델 미설치 환경에서도 연동 구조를 검증하기 위한 것이며
 * 결과는 model="mock"으로 저장되어 화면에 "테스트용(Mock) 결과"로 표시된다 (D-52).
 * 같은 프롬프트에는 항상 같은 결과를 돌려준다.
 */
@Component
@ConditionalOnProperty(prefix = "documind.ai", name = "provider", havingValue = "mock", matchIfMissing = true)
public class MockAiProvider implements AiProvider {

    public static final String MODEL_NAME = "mock";
    static final int QUOTE_LENGTH = 30;
    static final int SUMMARY_LENGTH = 100;
    static final int KEYWORD_COUNT = 5;
    private static final int MIN_KEYWORD_LENGTH = 2;

    private final ObjectMapper objectMapper;

    public MockAiProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String generate(String prompt) {
        if (prompt != null && prompt.contains(PromptMarkers.TASK_QNA)) {
            return toJson(answerQuestion(prompt));
        }
        if (prompt != null && prompt.contains(PromptMarkers.TASK_SUMMARY)) {
            return toJson(summarize(prompt));
        }
        throw new AiProviderException(ErrorCode.AI_ERROR, "Mock이 처리할 수 없는 프롬프트입니다.");
    }

    @Override
    public String modelName() {
        return MODEL_NAME;
    }

    /** 첫 번째 후보 Chunk의 앞 30자를 근거로 인용한다 (CODE_TASK CODE-002). */
    private Map<String, Object> answerQuestion(String prompt) {
        Map<String, Object> result = new LinkedHashMap<>();
        Matcher matcher = PromptMarkers.CHUNK_PATTERN.matcher(prompt);
        if (!matcher.find()) {
            result.put("answerable", false);
            result.put("answer", "");
            result.put("evidence", List.of());
            return result;
        }
        long chunkId = Long.parseLong(matcher.group(1));
        String chunkText = matcher.group(2).strip();
        String quote = chunkText.substring(0, Math.min(QUOTE_LENGTH, chunkText.length()));

        result.put("answerable", true);
        result.put("answer", "[Mock] 문서 조각 #" + chunkId + "의 내용을 근거로 만든 테스트용 답변입니다.");
        result.put("evidence", List.of(Map.of("chunkId", chunkId, "quote", quote)));
        return result;
    }

    /** 본문 앞부분을 요약으로, 자주 나온 단어를 키워드로 돌려준다. */
    private Map<String, Object> summarize(String prompt) {
        Matcher matcher = PromptMarkers.TEXT_PATTERN.matcher(prompt);
        String text = matcher.find() ? matcher.group(1) : "";
        String normalized = text.replaceAll("\\s+", " ").strip();
        String head = normalized.substring(0, Math.min(SUMMARY_LENGTH, normalized.length()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", "[Mock] " + head);
        result.put("keywords", frequentWords(normalized));
        return result;
    }

    private List<String> frequentWords(String text) {
        // 등장 순서를 유지해야 빈도가 같을 때 결과가 매번 같다
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String word : text.split("[^\\p{L}\\p{N}]+")) {
            if (word.length() >= MIN_KEYWORD_LENGTH) {
                counts.merge(word, 1, Integer::sum);
            }
        }
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        entries.sort((left, right) -> right.getValue() - left.getValue());
        return entries.stream().limit(KEYWORD_COUNT).map(Map.Entry::getKey).toList();
    }

    private String toJson(Map<String, Object> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new AiProviderException(ErrorCode.AI_ERROR, "Mock 응답을 만들지 못했습니다.", exception);
        }
    }
}
