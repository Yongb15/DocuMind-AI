package com.documind.service;

import com.documind.domain.AnswerStatus;
import java.util.List;

/**
 * 근거 검증 결과.
 *
 * @param aiAnswer AI가 낸 답변 원문. JSON을 읽지 못했으면 null
 * @param evidences VERIFIED일 때만 채운다 (CODE_TASK CODE-005 4-5)
 * @param reason 판정 사유와 거부된 chunkId. INFO 로그에 남긴다 (D-104)
 * @param detail 거부된 인용문·응답 원문의 앞 100자. 원문이 담겨 DEBUG 로그에만 남긴다 (D-104). 없으면 null
 */
public record VerificationResult(
        AnswerStatus status, String aiAnswer, List<EvidenceDraft> evidences, String reason, String detail) {

    public VerificationResult {
        evidences = List.copyOf(evidences);
    }

    static VerificationResult of(AnswerStatus status, String aiAnswer, String reason) {
        return new VerificationResult(status, aiAnswer, List.of(), reason, null);
    }

    static VerificationResult of(AnswerStatus status, String aiAnswer, String reason, String detail) {
        return new VerificationResult(status, aiAnswer, List.of(), reason, detail);
    }
}
