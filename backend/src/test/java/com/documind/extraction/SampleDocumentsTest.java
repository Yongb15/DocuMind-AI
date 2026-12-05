package com.documind.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 저장소의 samples/ 가상 문서가 실제 추출기로 읽히는지 확인한다 (CODE-008).
 * 시연·평가에 쓰는 파일이 깨지면 빌드에서 바로 드러나게 하기 위함이다.
 */
class SampleDocumentsTest {

    private static final Path SAMPLES = Path.of("..", "samples");

    @Test
    void TXT샘플3개는_UTF8문단으로_추출되고_가상문서표시가있다() throws IOException {
        TxtExtractorCreator creator = new TxtExtractorCreator();
        for (String name : List.of("연차휴가_운영지침.txt", "출장여비_정산기준.txt", "정보보안_기본수칙.txt")) {
            ExtractedText text = extract(creator, name);

            assertThat(text.segments()).as(name).hasSizeGreaterThanOrEqualTo(5);
            assertThat(text.segments().get(0).paragraph()).isEqualTo(1);
            assertThat(joined(text)).as(name).contains("가상 문서");
        }
    }

    @Test
    void PDF샘플2개는_페이지별로_한글이_추출된다() throws IOException {
        PdfExtractorCreator creator = new PdfExtractorCreator();

        ExtractedText safety = extract(creator, "연구실_안전관리_매뉴얼.pdf");
        assertThat(safety.segments()).extracting(TextSegment::page).containsExactly(1, 2, 3);
        assertThat(joined(safety)).contains("비상 샤워기로 15분 이상", "인화성 물질은 전용 시약장");

        ExtractedText academic = extract(creator, "학사일정_수강신청_안내.pdf");
        assertThat(academic.segments()).extracting(TextSegment::page).containsExactly(1, 2);
        assertThat(joined(academic)).contains("최대 18학점", "가상 문서");
    }

    private ExtractedText extract(TextExtractorCreator creator, String name) throws IOException {
        try (InputStream in = Files.newInputStream(SAMPLES.resolve(name))) {
            return creator.extract(in);
        }
    }

    private String joined(ExtractedText text) {
        return String.join("\n", text.segments().stream().map(TextSegment::text).toList());
    }
}
