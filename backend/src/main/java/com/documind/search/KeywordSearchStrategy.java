package com.documind.search;

import com.documind.domain.Chunk;
import com.documind.repository.ChunkRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 키워드 일치 점수 검색 (D-30, D-31). MVP 규모(문서 수십 건)를 전제로 Chunk를 메모리에 올려 점수를 계산한다.
 */
@Component
public class KeywordSearchStrategy implements SearchStrategy {

    static final int MIN_TOKEN_LENGTH = 2;

    /**
     * 질문 끝에 붙는 조사·어미. 긴 것부터 떼어야 "에서"가 "서"보다 먼저 맞는다.
     * 떼고 남은 말이 2글자 미만이면 떼지 않는다("휴가"의 "가", "제도"의 "도"를 지키기 위함).
     */
    static final List<String> SUFFIXES = List.of(
            "인가요", "입니까", "하나요", "에서", "에게", "으로", "나요", "까요", "해요",
            "은", "는", "이", "가", "을", "를", "에", "의", "와", "과", "로", "도", "만");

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

        List<ScoredChunk> scored = new ArrayList<>();
        for (Chunk chunk : candidates) {
            int score = score(tokens, chunk.getText());
            if (score > 0) {
                scored.add(new ScoredChunk(chunk, score));
            }
        }
        scored.sort(Comparator.comparingInt(ScoredChunk::score).reversed()
                .thenComparing(item -> item.chunk().getDocument().getId())
                .thenComparingInt(item -> item.chunk().getSequence()));
        return scored.stream().limit(topK).toList();
    }

    /** 공백·문장부호로 나누고 소문자화, 조사·어미 제거, 2글자 이상, 중복 제거. */
    static Set<String> tokenize(String text) {
        Set<String> tokens = new LinkedHashSet<>();
        if (text == null) {
            return tokens;
        }
        for (String word : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            String token = stripSuffix(word);
            if (token.length() >= MIN_TOKEN_LENGTH) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    private static String stripSuffix(String word) {
        for (String suffix : SUFFIXES) {
            if (word.endsWith(suffix) && word.length() - suffix.length() >= MIN_TOKEN_LENGTH) {
                return word.substring(0, word.length() - suffix.length());
            }
        }
        return word;
    }

    /** 토큰별로 Chunk 원문(소문자)에 나오는 횟수를 더한다. 원문 쪽 조사("연차는")도 부분 일치로 걸린다. */
    static int score(Set<String> tokens, String chunkText) {
        String text = chunkText.toLowerCase(Locale.ROOT);
        int total = 0;
        for (String token : tokens) {
            int from = 0;
            int found;
            while ((found = text.indexOf(token, from)) >= 0) {
                total++;
                from = found + token.length();
            }
        }
        return total;
    }
}
