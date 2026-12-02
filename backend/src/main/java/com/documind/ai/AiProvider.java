package com.documind.ai;

/**
 * AI 제공자 Adapter의 Target (05 설명서 3절, D-12).
 * 서비스는 이 인터페이스만 알고 Ollama URL·JSON 필드명은 구현체가 감춘다.
 * 구현체는 실패 시 AiProviderException만 던진다 (04 LSP 점검).
 */
public interface AiProvider {

    /** 프롬프트를 보내고 모델이 낸 JSON 문자열을 그대로 돌려준다. */
    String generate(String prompt);

    /** 결과 저장용 모델 이름. Mock은 "mock". */
    String modelName();
}
