package com.documind.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.documind.domain.AnswerStatus;
import com.documind.domain.Chunk;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.exception.ErrorCode;
import com.documind.service.EvidenceVerifier;
import com.documind.service.PromptBuilder;
import com.documind.service.VerificationResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** 실제 Ollama 없이 가짜 HTTP 서버로 OllamaAdapter의 요청 형식과 실패 처리를 확인한다 (CODE-009a). */
class OllamaAdapterTest {

    private static final String BASE_URL = "http://ollama.test";
    private static final String MODEL = "test-model:1b";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockRestServiceServer server;
    private OllamaAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new OllamaAdapter(builder.build(), MODEL);
    }

    @Test
    void generate_정상이면_response필드를_그대로돌려준다() throws Exception {
        String modelJson = "{\"answerable\":false,\"answer\":\"\",\"evidence\":[]}";
        server.expect(requestTo(BASE_URL + "/api/generate"))
                .andRespond(withSuccess(ollamaBody(modelJson), MediaType.APPLICATION_JSON));

        assertThat(adapter.generate("프롬프트")).isEqualTo(modelJson);
        assertThat(adapter.modelName()).isEqualTo(MODEL);
        server.verify();
    }

    @Test
    void generate_요청본문은_model_prompt_stream_false_format_json_temperature_0() throws Exception {
        server.expect(requestTo(BASE_URL + "/api/generate"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.model").value(MODEL))
                .andExpect(jsonPath("$.prompt").value("한글 프롬프트"))
                .andExpect(jsonPath("$.stream").value(false))
                .andExpect(jsonPath("$.format").value("json"))
                .andExpect(jsonPath("$.options.temperature").value(0))
                .andRespond(withSuccess(ollamaBody("{}"), MediaType.APPLICATION_JSON));

        adapter.generate("한글 프롬프트");
        server.verify();
    }

    @Test
    void generate_500이면_AI_ERROR() {
        server.expect(requestTo(BASE_URL + "/api/generate")).andRespond(withServerError());

        assertErrorCode(() -> adapter.generate("p"), ErrorCode.AI_ERROR);
    }

    @Test
    void generate_시간초과면_AI_TIMEOUT() {
        server.expect(requestTo(BASE_URL + "/api/generate"))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertErrorCode(() -> adapter.generate("p"), ErrorCode.AI_TIMEOUT);
    }

    @Test
    void generate_연결실패면_AI_ERROR() {
        server.expect(requestTo(BASE_URL + "/api/generate"))
                .andRespond(withException(new ConnectException("Connection refused")));

        assertErrorCode(() -> adapter.generate("p"), ErrorCode.AI_ERROR);
    }

    @Test
    void generate_response필드가없거나_JSON이아니면_AI_ERROR() {
        server.expect(requestTo(BASE_URL + "/api/generate"))
                .andRespond(withSuccess("{\"model\":\"x\",\"done\":true}", MediaType.APPLICATION_JSON));
        assertErrorCode(() -> adapter.generate("p"), ErrorCode.AI_ERROR);

        server.reset();
        server.expect(requestTo(BASE_URL + "/api/generate"))
                .andRespond(withSuccess("<html>not json</html>", MediaType.APPLICATION_JSON));
        assertErrorCode(() -> adapter.generate("p"), ErrorCode.AI_ERROR);
    }

    @Test
    void 생성자_model이비어있으면_기동시점에_명확한오류() {
        RestClient client = RestClient.create();

        assertThatThrownBy(() -> new OllamaAdapter(client, " "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DOCUMIND_AI_MODEL");
        assertThatThrownBy(() -> new OllamaAdapter(client, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void Mock과_같은계약_같은JSON이면_근거검증결과가_같다() throws Exception {
        // 04 LSP: Mock과 Ollama가 같은 JSON 문자열을 주면 EvidenceVerifier의 판정이 같아야 한다
        Chunk chunk = chunk(7L, "연차 휴가는 1년 이상 근무한 직원에게 15일을 부여한다.");
        String prompt = new PromptBuilder().buildQna("연차는 며칠?", List.of(chunk));
        EvidenceVerifier verifier = new EvidenceVerifier(objectMapper);

        for (MockScenario scenario : List.of(MockScenario.NORMAL, MockScenario.PARTIAL_FORGED,
                MockScenario.NOT_ANSWERABLE, MockScenario.BROKEN_JSON)) {
            String mockJson = new MockAiProvider(objectMapper, scenario).generate(prompt);
            server.reset();
            server.expect(requestTo(BASE_URL + "/api/generate"))
                    .andRespond(withSuccess(ollamaBody(mockJson), MediaType.APPLICATION_JSON));

            VerificationResult fromMock = verifier.verify(mockJson, List.of(chunk));
            VerificationResult fromOllama = verifier.verify(adapter.generate(prompt), List.of(chunk));

            assertThat(fromOllama.status()).as(scenario.name()).isEqualTo(fromMock.status());
            assertThat(fromOllama.evidences()).as(scenario.name()).isEqualTo(fromMock.evidences());
        }
        assertThat(verifier.verify(new MockAiProvider(objectMapper, MockScenario.NORMAL).generate(prompt),
                List.of(chunk)).status()).isEqualTo(AnswerStatus.VERIFIED);
    }

    @Test
    void 실패는_Mock과_같은예외타입이다() {
        String prompt = PromptMarkers.TASK_QNA;
        server.expect(requestTo(BASE_URL + "/api/generate")).andRespond(withServerError());

        assertThatThrownBy(() -> adapter.generate(prompt)).isInstanceOf(AiProviderException.class);
        assertThatThrownBy(() -> new MockAiProvider(objectMapper, MockScenario.EXCEPTION).generate(prompt))
                .isInstanceOf(AiProviderException.class);
    }

    private String ollamaBody(String response) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "model", MODEL, "created_at", "2026-12-03T00:00:00Z", "response", response, "done", true));
    }

    private Chunk chunk(Long id, String text) {
        Document document = new Document("연차 규정", FileType.TXT, null, List.of());
        document.addChunk(1, null, 1, text);
        Chunk created = document.getChunks().get(0);
        ReflectionTestUtils.setField(created, "id", id);
        return created;
    }

    private void assertErrorCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(AiProviderException.class)
                .extracting(exception -> ((AiProviderException) exception).getErrorCode())
                .isEqualTo(expected);
    }
}
