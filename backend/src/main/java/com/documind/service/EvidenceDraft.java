package com.documind.service;

import com.documind.domain.Chunk;

/** 검증을 통과한 근거 하나. 저장 시 AnswerEvidence가 된다. */
public record EvidenceDraft(Chunk chunk, String quote) {
}
