package com.documind.service;

import com.documind.domain.AnswerStatus;
import java.util.List;

/**
 * 근거 검증 결과.
 *
 * @param aiAnswer AI가 낸 답변 원문. JSON을 읽지 못했으면 null
 * @param evidences VERIFIED일 때만 채운다 (CODE_TASK CODE-005 4-5)
 */
public record VerificationResult(AnswerStatus status, String aiAnswer, List<EvidenceDraft> evidences, String reason) {

    public VerificationResult {
        evidences = List.copyOf(evidences);
    }

    static VerificationResult of(AnswerStatus status, String aiAnswer, String reason) {
        return new VerificationResult(status, aiAnswer, List.of(), reason);
    }
}
