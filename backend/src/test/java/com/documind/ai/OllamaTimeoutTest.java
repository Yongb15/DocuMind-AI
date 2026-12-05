package com.documind.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.documind.config.DocuMindProperties;
import com.documind.exception.ErrorCode;
import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.unit.DataSize;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * DEF-007: 실제 Ollama에서 읽기 시간 초과가 AI_ERROR로 분류되던 문제.
 * 응답을 보내지 않거나 도중에 멈추는 가짜 서버(소켓)로 실제 시간 초과를 재현한다.
 */
class OllamaTimeoutTest {

    private static final Duration SHORT_TIMEOUT = Duration.ofMillis(300);

    private ServerSocket server;
    private final CountDownLatch release = new CountDownLatch(1);

    @AfterEach
    void tearDown() throws IOException {
        release.countDown();
        if (server != null) {
            server.close();
        }
    }

    @Test
    void 연결은되지만_응답헤더가오지않으면_AI_TIMEOUT() throws Exception {
        startServer(null);

        assertErrorCode(adapter(), ErrorCode.AI_TIMEOUT);
    }

    @Test
    void 응답본문을읽는중에_멈추면_AI_TIMEOUT_DEF007() throws Exception {
        // 헤더와 본문 일부만 보내고 멈춘다: 본문 변환 단계의 시간 초과는 ResourceAccessException이 아닌
        // RestClientException으로 감싸여 와서, 수정 전에는 AI_ERROR로 분류됐다
        startServer("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: 500\r\n\r\n{\"response\":\"");

        assertErrorCode(adapter(), ErrorCode.AI_TIMEOUT);
    }

    @Test
    void 서버가없으면_시간초과가아니라_연결실패_AI_ERROR() throws Exception {
        int unusedPort;
        try (ServerSocket probe = new ServerSocket(0)) {
            unusedPort = probe.getLocalPort();
        }

        assertErrorCode(adapter(unusedPort), ErrorCode.AI_ERROR);
    }

    @Test
    void causedByTimeout은_원인사슬_깊은곳의_SocketTimeoutException도_찾는다() {
        RestClientException wrapped = new RestClientException("Error while extracting response",
                new HttpMessageNotReadableException("I/O error", new SocketTimeoutException("Read timed out"), null));

        assertThat(OllamaAdapter.causedByTimeout(wrapped)).isTrue();
        assertThat(OllamaAdapter.causedByTimeout(new RestClientException("other", new IOException("reset"))))
                .isFalse();
        assertThat(OllamaAdapter.causedByTimeout(new RestClientException("no cause"))).isFalse();
    }

    private void startServer(String partialResponse) throws IOException {
        server = new ServerSocket(0);
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                if (partialResponse != null) {
                    OutputStream out = socket.getOutputStream();
                    out.write(partialResponse.getBytes(StandardCharsets.UTF_8));
                    out.flush();
                }
                // 클라이언트가 시간 초과로 끊을 때까지 아무것도 보내지 않는다
                release.await(10, TimeUnit.SECONDS);
            } catch (IOException | InterruptedException ignored) {
                // 테스트 종료 시 소켓이 닫히며 생기는 예외는 무시한다
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private OllamaAdapter adapter() {
        return adapter(server.getLocalPort());
    }

    private OllamaAdapter adapter(int port) {
        DocuMindProperties properties = new DocuMindProperties(
                new DocuMindProperties.Upload(DataSize.ofMegabytes(20)),
                new DocuMindProperties.Chunk(800),
                new DocuMindProperties.Search(5),
                new DocuMindProperties.Summary(6000),
                new DocuMindProperties.Ai("ollama", "exaone3.5:2.4b", "http://localhost:" + port, SHORT_TIMEOUT,
                        "normal"));
        return new OllamaAdapter(RestClient.builder(), properties);
    }

    private void assertErrorCode(OllamaAdapter adapter, ErrorCode expected) {
        long startedAt = System.nanoTime();
        assertThatThrownBy(() -> adapter.generate("프롬프트"))
                .isInstanceOf(AiProviderException.class)
                .extracting(exception -> ((AiProviderException) exception).getErrorCode())
                .isEqualTo(expected);
        // 설정한 시간 초과(300ms) 근처에서 끝나야 한다(무한 대기 방지 확인)
        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofSeconds(5));
    }
}
