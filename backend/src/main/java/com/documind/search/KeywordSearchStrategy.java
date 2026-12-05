package com.documind.search;

import com.documind.domain.Chunk;
import com.documind.repository.ChunkRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 키워드 일치 점수 검색 (D-30, D-31, D-31a). MVP 규모(문서 수십 건)를 전제로 Chunk를 메모리에 올려 점수를 계산한다.
 *
 * <p>점수 = Σ(토큰 등장 횟수 × IDF), IDF = ln(1 + N/df). 모든 조각에 나오는 흔한 낱말보다 일부 조각에만 나오는
 * 낱말이 더 큰 점수를 받는다. 질문어("며칠", "어디" 등)는 원문에 없으므로 토큰에서 뺀다.
 */
@Component
public class KeywordSearchStrategy implements SearchStrategy {

    static final int MIN_TOKEN_LENGTH = 2;

    /**
     * 질문 끝에 붙는 조사·어미. 긴 것부터 떼어야 "에서"가 "서"보다 먼저 맞는다.
     * 떼고 남은 말이 2글자 미만이면 떼지 않는다("휴가"의 "가", "제도"의 "도"를 지키기 위함).
     */
    static final List<String> SUFFIXES = List.of(
            "인가요", "입니까", "하나요", "에서", "에게", "으로", "나요", "까요", "해요", "까지", "부터",
            "은", "는", "이", "가", "을", "를", "에", "의", "와", "과", "로", "도", "만");

    /** D-31a ①: 질문어 불용어. 조사·어미를 뗀 뒤 비교한다. */
    static final Set<String> STOP_WORDS = Set.of(
            "며칠", "무엇", "뭔가", "언제", "어디", "어떻게", "어떤", "누구", "얼마", "얼마나", "어느", "무슨", "몇", "왜");

    /** D-31a ④: 수량·날짜를 묻는 의문사. 이런 질문이면 동점일 때 수량 표현이 있는 조각을 앞에 둔다. */
    static final List<String> QUANTITY_WORDS = List.of("며칠", "몇", "얼마", "언제");

    /**
     * 수량 표현 = 숫자 + 단위. "제1조", "제2항" 같은 조문 번호는 숫자지만 답이 되는 수량이 아니므로
     * 단순히 "숫자가 있는가"로 보면 목적 조항이 앞에 오는 문제가 있어 단위까지 본다 (CODE-005a 실측).
     */
    private static final Pattern QUANTITY = Pattern.compile(
            "\\d+(?:[.,]\\d+)?\\s*(?:개월|시간|학점|퍼센트|리터|일|년|월|주|시|분|초|원|회|명|개|박|권|km|%)");

    private final ChunkRepository chunkRepository;

    public KeywordSearchStrategy(ChunkRepository chunkRepository) {
        this.chunkRepository = chunkRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScoredChunk> search(String query, Long documentId, int topK) {
        Set<String> tokens = tokenize(query);
        if (tokens.isEmpty()) {
            return List.of();
        }
        List<Chunk> candidates = documentId == null
                ? chunkRepository.findAllWithDocument()
                : chunkRepository.findAllWithDocumentByDocumentId(documentId);
        Map<String, Double> idf = idf(tokens, candidates);

        List<ScoredChunk> scored = new ArrayList<>();
        for (Chunk chunk : candidates) {
            double score = score(tokens, chunk.getText(), idf);
            if (score > 0) {
                scored.add(new ScoredChunk(chunk, score));
            }
        }
        scored.sort(ordering(asksQuantity(query)));
        return scored.stream().limit(topK).toList();
    }

    /** 점수 내림차순 → (수량 질문이면) 수량 표현이 있는 조각 우선 → 문서 id → 순번. 정렬 키만 추가하고 점수는 바꾸지 않는다. */
    private static Comparator<ScoredChunk> ordering(boolean asksQuantity) {
        Comparator<ScoredChunk> byScore = Comparator.comparingDouble(ScoredChunk::score).reversed();
        if (asksQuantity) {
            byScore = byScore.thenComparing(item -> !containsQuantity(item.chunk().getText()));
        }
        return byScore
                .thenComparing(item -> item.chunk().getDocument().getId())
                .thenComparingInt(item -> item.chunk().getSequence());
    }

    /** 공백·문장부호로 나누고 소문자화, 조사·어미 제거, 질문어 제외, 2글자 이상, 중복 제거. */
    static Set<String> tokenize(String text) {
        Set<String> tokens = new LinkedHashSet<>();
        if (text == null) {
            return tokens;
        }
        for (String word : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            String token = stripSuffix(word);
            if (token.length() >= MIN_TOKEN_LENGTH && !STOP_WORDS.contains(token)) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    static boolean asksQuantity(String query) {
        return query != null && QUANTITY_WORDS.stream().anyMatch(query::contains);
    }

    static boolean containsQuantity(String text) {
        return QUANTITY.matcher(text).find();
    }

    private static String stripSuffix(String word) {
        for (String suffix : SUFFIXES) {
            if (word.endsWith(suffix) && word.length() - suffix.length() >= MIN_TOKEN_LENGTH) {
                return word.substring(0, word.length() - suffix.length());
            }
        }
        return word;
    }

    /** IDF = ln(1 + N/df). N은 검색 범위의 조각 수, df는 그 토큰이 나오는 조각 수. df가 0이면 점수에 기여하지 않는다. */
    static Map<String, Double> idf(Set<String> tokens, List<Chunk> candidates) {
        Map<String, Double> result = new HashMap<>();
        int total = candidates.size();
        for (String token : tokens) {
            long documentFrequency = candidates.stream()
                    .filter(chunk -> chunk.getText().toLowerCase(Locale.ROOT).contains(token))
                    .count();
            result.put(token, documentFrequency == 0 ? 0.0 : Math.log(1.0 + (double) total / documentFrequency));
        }
        return result;
    }

    /** 토큰별로 Chunk 원문(소문자)에 나오는 횟수 × IDF를 더한다. 원문 쪽 조사("연차는")도 부분 일치로 걸린다. */
    static double score(Set<String> tokens, String chunkText, Map<String, Double> idf) {
        String text = chunkText.toLowerCase(Locale.ROOT);
        double total = 0;
        for (String token : tokens) {
            int count = 0;
            int from = 0;
            int found;
            while ((found = text.indexOf(token, from)) >= 0) {
                count++;
                from = found + token.length();
            }
            total += count * idf.getOrDefault(token, 0.0);
        }
        return total;
    }
}
