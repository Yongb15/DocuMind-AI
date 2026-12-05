package com.documind.extraction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TxtTextExtractorTest {

    private final TxtExtractorCreator creator = new TxtExtractorCreator();

    @Test
    void extract_빈줄기준으로_문단을나누고_1부터번호를붙인다() {
        // given: 제목 덩어리 + 공백·탭만 있는 줄 + 빈 줄 여러 개 + CRLF (D-77)
        String text = "제1장 총칙\r\n\r\n제1조 목적\r\n이 규정은 휴가를 정한다.\r\n \t \r\n\r\n\r\n제2조 정의";

        // when
        ExtractedText result = creator.extract(utf8(text));

        // then
        assertThat(result.segments()).extracting(TextSegment::paragraph).containsExactly(1, 2, 3);
        assertThat(result.segments()).extracting(TextSegment::text)
                .containsExactly("제1장 총칙", "제1조 목적\n이 규정은 휴가를 정한다.", "제2조 정의");
        assertThat(result.segments()).allSatisfy(segment -> assertThat(segment.page()).isNull());
    }

    @Test
    void extract_UTF8_BOM은_제거한다() {
        // given
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] body = "첫 문단".getBytes(StandardCharsets.UTF_8);
        byte[] content = new byte[bom.length + body.length];
        System.arraycopy(bom, 0, content, 0, bom.length);
        System.arraycopy(body, 0, content, bom.length, body.length);

        // when
        ExtractedText result = creator.extract(new ByteArrayInputStream(content));

        // then
        assertThat(result.segments().get(0).text()).isEqualTo("첫 문단");
    }

    @Test
    void extract_UTF8이아니면_UNREADABLE_FILE() {
        // given: Windows 메모장의 한글 기본 인코딩(CP949)
        byte[] content = "한글 문서".getBytes(Charset.forName("MS949"));

        // when, then
        assertErrorCode(() -> creator.extract(new ByteArrayInputStream(content)), ErrorCode.UNREADABLE_FILE);
    }

    @Test
    void extract_공백과줄바꿈만있으면_EMPTY_DOCUMENT() {
        assertErrorCode(() -> creator.extract(utf8(" \n\t\n  \r\n")), ErrorCode.EMPTY_DOCUMENT);
    }

    private ByteArrayInputStream utf8(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    static void assertErrorCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(DocuMindException.class)
                .extracting(exception -> ((DocuMindException) exception).getErrorCode())
                .isEqualTo(expected);
    }
}
