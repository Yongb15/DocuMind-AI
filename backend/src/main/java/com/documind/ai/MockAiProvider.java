package com.documind.ai;

import com.documind.config.DocuMindProperties;
import com.documind.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * AiProvider의 테스트 대역 (D-12, CLAUDE.md 5절). 모델 미설치 환경에서도 연동 구조를 검증하기 위한 것이며
 * 결과는 model="mock"으로 저장되어 화면에 "테스트용(Mock) 결과"로 표시된다 (D-52).
 * 같은 프롬프트와 시나리오에는 항상 같은 결과를 돌려준다.
 */
@Component
@ConditionalOnProperty(prefix = "documind.ai", name = "provider", havingValue = "mock", matchIfMissing = true)
public class MockAiProvider implements AiProvider {

    public static final String MODEL_NAME = "mock";
    public static final long FORGED_CHUNK_ID = 999_999_999L;
    public static final String FORGED_QUOTE = "이 문장은 원문에 없는 Mock 위조 인용문입니다";
    public static final String UNKNOWN_KEYWORD = "원문에없는Mock키워드";
    static final int QUOTE_LENGTH = 30;
    static final int SUMMARY_LENGTH = 100;
    static final int KEYWORD_COUNT = 5;
    private static final int MIN_KEYWORD_LENGTH = 2;
    private static final String BROKEN_JSON = "{\"answerable\": true, \"answer\": \"[Mock] 응답이 중간에 끊겼";

    private final ObjectMapper objectMapper;
    private volatile MockScenario scenario;
    private volatile String lastPrompt;

    @Autowired
    public MockAiProvider(ObjectMapper objectMapper, DocuMindProperties properties) {
        this(objectMapper, MockScenario.fromConfig(properties.ai().mockScenario()));
    }

    MockAiProvider(ObjectMapper objectMapper, MockScenario scenario) {
        this.objectMapper = objectMapper;
        this.scenario = scenario;
    }

    @Override
    public String generate(String prompt) {
        lastPrompt = prompt;
        MockScenario current = scenario;
        if (current == MockScenario.EXCEPTION) {
            throw new AiProviderException(ErrorCode.AI_ERROR, "[Mock] AI 호출 실패 시나리오");
        }
        if (current == MockScenario.TIMEOUT) {
            // 실제로 기다리지 않고 시간 초과를 흉내 낸다 (CODE_TASK CODE-005)
            throw new AiProviderException(ErrorCode.AI_TIMEOUT, "[Mock] AI 응답 시간 초과 시나리오");
        }
        if (current == MockScenario.BROKEN_JSON) {
            return BROKEN_JSON;
        }
        if (prompt != null && prompt.contains(PromptMarkers.TASK_QNA)) {
            return toJson(answerQuestion(prompt, current));
        }
        if (prompt != null && prompt.contains(PromptMarkers.TASK_SUMMARY)) {
            return toJson(summarize(prompt, current));
        }
        throw new AiProviderException(ErrorCode.AI_ERROR, "Mock이 처리할 수 없는 프롬프트입니다.");
    }

    @Override
    public String modelName() {
        return MODEL_NAME;
    }

    /** 테스트 전용: 마지막으로 받은 프롬프트. AI가 호출되지 않았으면 null (TC-F03-03). */
    public String lastPrompt() {
        return lastPrompt;
    }

    /** 테스트 전용: 시나리오를 바꾸고 기록을 지운다. 앱 실행 중에는 설정값으로만 정한다. */
    public void resetForTest(MockScenario newScenario) {
        this.scenario = newScenario;
        this.lastPrompt = null;
    }

    public MockScenario scenario() {
        return scenario;
    }

    private Map<String, Object> answerQuestion(String prompt, MockScenario current) {
        List<Long> chunkIds = new ArrayList<>();
        List<String> quotes = new ArrayList<>();
        Matcher matcher = PromptMarkers.CHUNK_PATTERN.matcher(prompt);
        while (matcher.find()) {
            String chunkText = matcher.group(2).strip();
            chunkIds.add(Long.parseLong(matcher.group(1)));
            quotes.add(chunkText.substring(0, Math.min(QUOTE_LENGTH, chunkText.length())));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        if (chunkIds.isEmpty() || current == MockScenario.NOT_ANSWERABLE) {
            result.put("answerable", false);
            result.put("answer", "");
            result.put("evidence", List.of());
            return result;
        }

        long firstId = chunkIds.get(0);
        String firstQuote = quotes.get(0);
        List<Map<String, Object>> evidence = switch (current) {
            case FORGED_CHUNK_ID -> List.of(evidenceOf(FORGED_CHUNK_ID, firstQuote));
            case QUOTE_NOT_IN_SOURCE -> List.of(evidenceOf(firstId, FORGED_QUOTE));
            // 근거 2개 중 1개만 위조: 하나라도 어긋나면 INVALID_EVIDENCE인지 확인하기 위함 (TC-F03-E05)
            case PARTIAL_FORGED -> List.of(evidenceOf(firstId, firstQuote), evidenceOf(firstId, FORGED_QUOTE));
            case EMPTY_EVIDENCE -> List.of();
            default -> List.of(evidenceOf(firstId, firstQuote));
        };
        result.put("answerable", true);
        result.put("answer", "[Mock] 문서 조각 #" + firstId + "의 내용을 근거로 만든 테스트용 답변입니다.");
        result.put("evidence", evidence);
        return result;
    }

    private Map<String, Object> evidenceOf(long chunkId, String quote) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("chunkId", chunkId);
        item.put("quote", quote);
        return item;
    }

    /** 본문 앞부분을 요약으로, 자주 나온 단어를 키워드로 돌려준다. */
    private Map<String, Object> summarize(String prompt, MockScenario current) {
        Matcher matcher = PromptMarkers.TEXT_PATTERN.matcher(prompt);
        String text = matcher.find() ? matcher.group(1) : "";
        String normalized = text.replaceAll("\\s+", " ").strip();
        String head = normalized.substring(0, Math.min(SUMMARY_LENGTH, normalized.length()));

        List<String> keywords = new ArrayList<>(frequentWords(normalized));
        if (current == MockScenario.SUMMARY_UNKNOWN_KEYWORD) {
            // 원문 대조(D-42)에서 "원문 미확인"으로 표시되는지 확인하기 위한 가짜 키워드 (TC-F02-03)
            keywords.add(UNKNOWN_KEYWORD);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", "[Mock] " + head);
        result.put("keywords", keywords);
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
