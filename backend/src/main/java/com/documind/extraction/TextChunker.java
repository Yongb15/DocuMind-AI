package com.documind.extraction;

import com.documind.config.DocuMindProperties;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 추출된 단위(페이지·문단)를 최대 길이 이하 조각으로 나눈다 (D-22: 오버랩 없음).
 * 하나의 조각은 한 페이지·문단 안에만 있으므로 위치 정보가 그대로 유지된다.
 */
@Component
public class TextChunker {

    private static final String SENTENCE_ENDINGS = ".?!。";

    private final int maxLength;

    // 테스트용 생성자가 하나 더 있어 Spring이 쓸 생성자를 명시한다 (생성자 주입)
    @Autowired
    public TextChunker(DocuMindProperties properties) {
        this(properties.chunk().maxLength());
    }

    TextChunker(int maxLength) {
        this.maxLength = maxLength;
    }

    public List<ChunkDraft> split(ExtractedText text) {
        List<ChunkDraft> drafts = new ArrayList<>();
        for (TextSegment segment : text.segments()) {
            for (String piece : splitSegment(segment.text())) {
                drafts.add(new ChunkDraft(drafts.size() + 1, segment.page(), segment.paragraph(), piece));
            }
        }
        return drafts;
    }

    private List<String> splitSegment(String segmentText) {
        List<String> pieces = new ArrayList<>();
        String rest = segmentText.strip();
        while (rest.length() > maxLength) {
            int cut = findCut(rest);
            addIfNotBlank(pieces, rest.substring(0, cut));
            rest = rest.substring(cut).strip();
        }
        addIfNotBlank(pieces, rest);
        return pieces;
    }

    /**
     * 단어·문장이 잘리면 AI 인용문이 조각 경계를 걸쳐 근거 검증에 실패하기 쉬우므로(CODE-001 C-1)
     * 앞쪽 절반이 지나면 문장 끝 → 공백 순으로 자를 위치를 찾고, 없을 때만 최대 길이에서 자른다.
     */
    private int findCut(String text) {
        int minCut = maxLength / 2;
        int sentenceCut = -1;
        int spaceCut = -1;
        for (int index = maxLength; index > minCut; index--) {
            char previous = text.charAt(index - 1);
            char current = text.charAt(index);
            if (sentenceCut < 0 && SENTENCE_ENDINGS.indexOf(previous) >= 0 && Character.isWhitespace(current)) {
                sentenceCut = index;
                break;
            }
            if (spaceCut < 0 && Character.isWhitespace(current)) {
                spaceCut = index;
            }
        }
        int cut = sentenceCut > 0 ? sentenceCut : (spaceCut > 0 ? spaceCut : maxLength);
        // 이모지 같은 서로게이트 쌍이 반으로 잘리지 않게 한다
        if (Character.isHighSurrogate(text.charAt(cut - 1))) {
            cut--;
        }
        return cut;
    }

    private void addIfNotBlank(List<String> pieces, String piece) {
        String stripped = piece.strip();
        if (!stripped.isEmpty()) {
            pieces.add(stripped);
        }
    }
}
