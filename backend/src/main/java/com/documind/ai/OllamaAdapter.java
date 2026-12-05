package com.documind.ai;

import com.documind.config.DocuMindProperties;
import com.documind.exception.ErrorCode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.SocketTimeoutException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Ollama REST API(Adaptee)를 AiProvider(Target)로 맞추는 Adapter (05 설명서 3절, D-12).
 * 서비스는 Ollama의 URL·요청·응답 형식을 모르고, 설정(provider=ollama)만 바꾸면 Mock 대신 이 구현이 쓰인다 (NFR-04).
 * 실패는 모두 AiProviderException으로 바꿔 Mock과 같은 계약을 지킨다 (04 LSP 점검).
 */
@Component
@ConditionalOnProperty(prefix = "documind.ai", name = "provider", havingValue = "ollama")
public class OllamaAdapter implements AiProvider {

    static final String GENERATE_PATH = "/api/generate";
    static final String MISSING_MODEL_MESSAGE =
            "documind.ai.provider=ollama이면 사용할 모델명을 documind.ai.model(환경변수 DOCUMIND_AI_MODEL)에 지정해야 합니다.";
    private static final Logger log = LoggerFactory.getLogger(OllamaAdapter.class);

    private final RestClient restClient;
    private final String model;

    @Autowired
    public OllamaAdapter(RestClient.Builder builder, DocuMindProperties properties) {
        this(builder.baseUrl(properties.ai().baseUrl())
                        .requestFactory(timeoutFactory(properties.ai()))
                        .build(),
                properties.ai().model());
    }

    /** 테스트에서 가짜 서버(MockRestServiceServer)에 묶은 RestClient를 넣기 위한 생성자. */
    OllamaAdapter(RestClient restClient, String model) {
        this.model = requireModel(model);
        this.restClient = restClient;
    }

    @Override
    public String generate(String prompt) {
        long startedAt = System.nanoTime();
        try {
            GenerateResponse body = restClient.post()
                    .uri(GENERATE_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new GenerateRequest(model, prompt, false, "json", Map.of("temperature", 0)))
                    .retrieve()
                    .body(GenerateResponse.class);
            if (body == null || body.response() == null) {
                throw new AiProviderException(ErrorCode.AI_ERROR, "Ollama 응답에 response 필드가 없습니다.");
            }
            log.info("Ollama 호출 model={} 소요={}ms 응답={}자", model, (System.nanoTime() - startedAt) / 1_000_000,
                    body.response().length());
            return body.response();
        } catch (RestClientResponseException exception) {
            throw new AiProviderException(ErrorCode.AI_ERROR,
                    "Ollama가 오류를 응답했습니다. (HTTP " + exception.getStatusCode().value() + ")", exception);
        } catch (RestClientException exception) {
            // 시간 초과는 연결 단계면 ResourceAccessException, 응답 본문을 읽는 중이면 다른 RestClientException으로
            // 감싸여 온다(DEF-007). 예외 종류가 아니라 원인 사슬로 판단한다.
            if (causedByTimeout(exception)) {
                throw new AiProviderException(ErrorCode.AI_TIMEOUT, "Ollama 응답 시간이 초과되었습니다.", exception);
            }
            if (exception instanceof ResourceAccessException) {
                throw new AiProviderException(ErrorCode.AI_ERROR, "Ollama 서버에 연결할 수 없습니다.", exception);
            }
            throw new AiProviderException(ErrorCode.AI_ERROR, "Ollama 응답을 읽지 못했습니다.", exception);
        }
    }

    static boolean causedByTimeout(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException) {
                return true;
            }
            if (cause.getCause() == cause) {
                return false;
            }
        }
        return false;
    }

    @Override
    public String modelName() {
        return model;
    }

    /** D-50(모델 미확정) 상태에서 provider만 ollama로 바꾸면 첫 질문에서야 실패하므로, 기동 시점에 알려 준다. */
    static String requireModel(String model) {
        if (model == null || model.isBlank()) {
            throw new IllegalStateException(MISSING_MODEL_MESSAGE);
        }
        return model.strip();
    }

    private static SimpleClientHttpRequestFactory timeoutFactory(DocuMindProperties.Ai ai) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(ai.timeout());
        factory.setReadTimeout(ai.timeout());
        return factory;
    }

    /** Ollama /api/generate 요청. format=json으로 JSON만 출력하게 하고, temperature 0으로 답을 고정한다. */
    record GenerateRequest(String model, String prompt, boolean stream, String format, Map<String, Object> options) {
    }

    /** 응답에는 생성 시간 등 다른 필드도 많지만 response만 쓴다. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GenerateResponse(String response) {
    }
}
