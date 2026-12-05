package com.documind.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.documind.domain.AnswerStatus;
import com.documind.domain.Chunk;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** CODE_TASK CODE-005 필수: EvidenceVerifier 판정 순서와 공백 제거 비교 (D-34, D-35). */
class EvidenceVerifierTest {

    private final EvidenceVerifier verifier = new EvidenceVerifier(new ObjectMapper());
    private Chunk leave;
    private Chunk overtime;
    private List<Chunk> candidates;

    @BeforeEach
    void setUp() {
        Document document = new Document("근무 규정", FileType.PDF, null, List.of());
        document.addChunk(1, 1, null, "연차 휴가는 1년 이상 근무한 직원에게 15일을 부여한다.");
        // QA 실측(DOC-001): PDFBox가 줄 끝을 \r\n으로 넣어 "7\r\n일 연장"처럼 저장된다
        document.addChunk(2, 2, null, "시간외 근무는 주 12시간을 넘을 수 없으며 승인 시 7\r\n일 연장할 수 있다.");
        leave = document.getChunks().get(0);
        overtime = document.getChunks().get(1);
        ReflectionTestUtils.setField(leave, "id", 11L);
        ReflectionTestUtils.setField(overtime, "id", 12L);
        candidates = List.of(leave, overtime);
    }

    @Test
    void verify_정상근거면_VERIFIED와_근거목록() {
        VerificationResult result = verify("{\"answerable\":true,\"answer\":\"15일입니다.\","
                + "\"evidence\":[{\"chunkId\":11,\"quote\":\"연차 휴가는 1년 이상 근무한 직원에게 15일\"}]}");

        assertThat(result.status()).isEqualTo(AnswerStatus.VERIFIED);
        assertThat(result.aiAnswer()).isEqualTo("15일입니다.");
        assertThat(result.evidences()).extracting(EvidenceDraft::chunk).containsExactly(leave);
    }

    @Test
    void verify_원문은_CRLF로끊겼어도_공백을모두지우고비교해_VERIFIED() {
        // DOC-001: 원문 "7\r\n일 연장", 인용문 "7일 연장"
        VerificationResult crlf = verify(answer(12, "승인 시 7일 연장할 수 있다"));
        // 반대 방향: 인용문에 줄바꿈·여러 공백이 있어도 통과
        VerificationResult spaced = verify(answer(12, "승인  시\n7 일 연장"));

        assertThat(crlf.status()).isEqualTo(AnswerStatus.VERIFIED);
        assertThat(spaced.status()).isEqualTo(AnswerStatus.VERIFIED);
    }

    @Test
    void verify_NBSP와_전각공백도_공백으로보고_VERIFIED_DEF004() {
        // 원문에 NBSP(U+00A0)·전각 공백(U+3000), 인용문은 일반 공백
        ReflectionTestUtils.setField(leave, "text", "연차 휴가는　1년 이상 근무한 직원에게 15일을 부여한다.");
        VerificationResult sourceHasNbsp = verify(answer(11, "연차 휴가는 1년 이상"));
        // 반대로 인용문에 NBSP·전각 공백
        VerificationResult quoteHasNbsp = verify(answer(12, "승인 시　7일 연장"));

        assertThat(sourceHasNbsp.status()).isEqualTo(AnswerStatus.VERIFIED);
        assertThat(quoteHasNbsp.status()).isEqualTo(AnswerStatus.VERIFIED);
        assertThat(EvidenceVerifier.containsIgnoringWhitespace("가 나　다", "가나다")).isTrue();
        // 공백만 다른 게 아니라 글자가 다르면 여전히 불일치
        assertThat(EvidenceVerifier.containsIgnoringWhitespace("가 나", "가다")).isFalse();
    }

    @Test
    void verify_후보에없는chunkId면_INVALID_EVIDENCE() {
        assertThat(verify(answer(999, "연차 휴가는")).status()).isEqualTo(AnswerStatus.INVALID_EVIDENCE);
    }

    @Test
    void verify_원문에없는인용문이면_INVALID_EVIDENCE() {
        assertThat(verify(answer(11, "연차 휴가는 20일을 부여한다")).status()).isEqualTo(AnswerStatus.INVALID_EVIDENCE);
    }

    @Test
    void verify_다른조각의_인용문이면_INVALID_EVIDENCE() {
        // 인용문 자체는 원문에 있지만 chunkId가 가리키는 조각에는 없음
        assertThat(verify(answer(11, "주 12시간을 넘을 수 없으며")).status()).isEqualTo(AnswerStatus.INVALID_EVIDENCE);
    }

    @Test
    void verify_근거2개중_1개만위조여도_INVALID_EVIDENCE() {
        VerificationResult result = verify("{\"answerable\":true,\"answer\":\"답\",\"evidence\":["
                + "{\"chunkId\":11,\"quote\":\"연차 휴가는\"},{\"chunkId\":12,\"quote\":\"없는 문장\"}]}");

        assertThat(result.status()).isEqualTo(AnswerStatus.INVALID_EVIDENCE);
        assertThat(result.evidences()).isEmpty();
        assertThat(result.aiAnswer()).isEqualTo("답");
    }

    @Test
    void verify_빈evidence나_answerable_false면_NO_EVIDENCE() {
        assertThat(verify("{\"answerable\":true,\"answer\":\"답\",\"evidence\":[]}").status())
                .isEqualTo(AnswerStatus.NO_EVIDENCE);
        assertThat(verify("{\"answerable\":false,\"answer\":\"\",\"evidence\":[]}").status())
                .isEqualTo(AnswerStatus.NO_EVIDENCE);
        // answerable=false가 근거보다 우선한다
        assertThat(verify("{\"answerable\":false,\"answer\":\"\",\"evidence\":[{\"chunkId\":11,\"quote\":\"연차\"}]}")
                .status()).isEqualTo(AnswerStatus.NO_EVIDENCE);
    }

    @Test
    void verify_깨진JSON이나_JSON이아니면_AI_ERROR() {
        assertThat(verify("{\"answerable\": true, \"answer\": \"끊긴").status()).isEqualTo(AnswerStatus.AI_ERROR);
        assertThat(verify("```json\n{}\n```").status()).isEqualTo(AnswerStatus.AI_ERROR);
        assertThat(verify("").status()).isEqualTo(AnswerStatus.AI_ERROR);
        assertThat(verify(null).status()).isEqualTo(AnswerStatus.AI_ERROR);
        assertThat(verify("[1,2]").status()).isEqualTo(AnswerStatus.AI_ERROR);
    }

    @Test
    void verify_필수필드누락이나_형식이틀리면_AI_ERROR() {
        assertThat(verify("{\"answer\":\"답\",\"evidence\":[]}").status()).isEqualTo(AnswerStatus.AI_ERROR);
        assertThat(verify("{\"answerable\":true,\"evidence\":[]}").status()).isEqualTo(AnswerStatus.AI_ERROR);
        assertThat(verify("{\"answerable\":true,\"answer\":\"답\"}").status()).isEqualTo(AnswerStatus.AI_ERROR);
        assertThat(verify("{\"answerable\":\"yes\",\"answer\":\"답\",\"evidence\":[]}").status())
                .isEqualTo(AnswerStatus.AI_ERROR);
        assertThat(verify("{\"answerable\":true,\"answer\":\"답\",\"evidence\":\"11\"}").status())
                .isEqualTo(AnswerStatus.AI_ERROR);
    }

    @Test
    void verify_근거는있는데_답변이비면_AI_ERROR() {
        assertThat(verify("{\"answerable\":true,\"answer\":\"  \",\"evidence\":[{\"chunkId\":11,\"quote\":\"연차\"}]}")
                .status()).isEqualTo(AnswerStatus.AI_ERROR);
    }

    @Test
    void verify_근거항목의_quote가비었거나_chunkId가숫자가아니면_INVALID_EVIDENCE() {
        assertThat(verify(answer(11, " ")).status()).isEqualTo(AnswerStatus.INVALID_EVIDENCE);
        assertThat(verify("{\"answerable\":true,\"answer\":\"답\",\"evidence\":[{\"chunkId\":\"abc\",\"quote\":\"연차\"}]}")
                .status()).isEqualTo(AnswerStatus.INVALID_EVIDENCE);
        assertThat(verify("{\"answerable\":true,\"answer\":\"답\",\"evidence\":[{\"quote\":\"연차\"}]}")
                .status()).isEqualTo(AnswerStatus.INVALID_EVIDENCE);
    }

    private VerificationResult verify(String aiJson) {
        return verifier.verify(aiJson, candidates);
    }

    private String answer(long chunkId, String quote) {
        return "{\"answerable\":true,\"answer\":\"답변\",\"evidence\":[{\"chunkId\":" + chunkId
                + ",\"quote\":\"" + quote.replace("\n", "\\n") + "\"}]}";
    }
}
