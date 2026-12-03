package com.documind.dto;

import com.documind.ai.MockAiProvider;
import com.documind.domain.KeywordItem;
import com.documind.domain.Summary;
import java.util.List;

/**
 * 문서 요약과 키워드 (F-02). 요약은 항상 AI 결과이므로 aiGenerated는 true이고,
 * 키워드마다 원문 대조 결과(foundInText)를 함께 준다 (D-42).
 */
public record SummaryResponse(
        Long documentId,
        String summary,
        List<KeywordItem> keywords,
        int verifiedKeywordCount,
        String model,
        boolean aiGenerated,
        boolean mock) {

    public static SummaryResponse from(Long documentId, Summary summary) {
        if (summary == null) {
            return null;
        }
        List<KeywordItem> keywords = summary.getKeywords();
        int verified = (int) keywords.stream().filter(KeywordItem::foundInText).count();
        return new SummaryResponse(
                documentId,
                summary.getText(),
                keywords,
                verified,
                summary.getModel(),
                true,
                MockAiProvider.MODEL_NAME.equals(summary.getModel()));
    }
}
