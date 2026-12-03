package com.documind.extraction;

import static com.documind.extraction.TxtTextExtractorTest.assertErrorCode;
import static org.assertj.core.api.Assertions.assertThat;

import com.documind.exception.ErrorCode;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PdfTextExtractorTest {

    private final PdfExtractorCreator creator = new PdfExtractorCreator();

    @Test
    void extract_페이지별로추출하고_페이지번호는1부터다() {
        // given: 2쪽은 글자 없는 페이지
        byte[] pdf = TestPdfs.withPages("Leave policy page one", "", "Travel expense page three");

        // when
        ExtractedText result = creator.extract(new ByteArrayInputStream(pdf));

        // then: 빈 페이지는 건너뛰되 페이지 번호는 원래 번호를 유지한다
        assertThat(result.segments()).extracting(TextSegment::page).containsExactly(1, 3);
        assertThat(result.segments()).extracting(TextSegment::text)
                .containsExactly("Leave policy page one", "Travel expense page three");
        assertThat(result.segments()).allSatisfy(segment -> assertThat(segment.paragraph()).isNull());
    }

    @Test
    void extract_글자없는PDF는_EMPTY_DOCUMENT() {
        // given: 스캔 이미지 PDF처럼 텍스트 레이어가 없는 PDF
        byte[] pdf = TestPdfs.withPages("", "");

        // when, then
        assertErrorCode(() -> creator.extract(new ByteArrayInputStream(pdf)), ErrorCode.EMPTY_DOCUMENT);
    }

    @Test
    void extract_확장자만PDF인_텍스트파일은_UNREADABLE_FILE() {
        byte[] fake = "this is not a pdf".getBytes(StandardCharsets.UTF_8);

        assertErrorCode(() -> creator.extract(new ByteArrayInputStream(fake)), ErrorCode.UNREADABLE_FILE);
    }

    @Test
    void extract_헤더만있고_손상된PDF는_UNREADABLE_FILE() {
        byte[] broken = "%PDF-1.7\n%%garbage without objects".getBytes(StandardCharsets.US_ASCII);

        assertErrorCode(() -> creator.extract(new ByteArrayInputStream(broken)), ErrorCode.UNREADABLE_FILE);
    }
}
