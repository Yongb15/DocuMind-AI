package com.documind.extraction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.documind.domain.FileType;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExtractorCreatorRegistryTest {

    @Test
    void creatorFor_등록된형식이면_해당Creator를_돌려준다() {
        // given
        ExtractorCreatorRegistry registry =
                new ExtractorCreatorRegistry(List.of(new PdfExtractorCreator(), new TxtExtractorCreator()));

        // when, then
        assertThat(registry.creatorFor(FileType.PDF)).isInstanceOf(PdfExtractorCreator.class);
        assertThat(registry.creatorFor(FileType.TXT)).isInstanceOf(TxtExtractorCreator.class);
    }

    @Test
    void creatorFor_등록되지않은형식이면_UNSUPPORTED_FILE_TYPE() {
        // given: PDF Creator가 없는 Registry
        ExtractorCreatorRegistry registry = new ExtractorCreatorRegistry(List.of(new TxtExtractorCreator()));

        // when, then
        assertThatThrownBy(() -> registry.creatorFor(FileType.PDF))
                .isInstanceOf(DocuMindException.class)
                .extracting(exception -> ((DocuMindException) exception).getErrorCode())
                .isEqualTo(ErrorCode.UNSUPPORTED_FILE_TYPE);
    }

    @Test
    void 생성자_같은형식Creator가_두개면_예외() {
        assertThatThrownBy(() -> new ExtractorCreatorRegistry(
                List.of(new TxtExtractorCreator(), new TxtExtractorCreator())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void fromFileName_확장자는_대소문자를_구분하지않고_지원형식만_인식한다() {
        assertThat(FileType.fromFileName("규정.PDF")).contains(FileType.PDF);
        assertThat(FileType.fromFileName("a.b.txt")).contains(FileType.TXT);
        assertThat(FileType.fromFileName("보고서.docx")).isEmpty();
        assertThat(FileType.fromFileName("확장자없음")).isEmpty();
        assertThat(FileType.fromFileName("끝점.")).isEmpty();
        assertThat(FileType.fromFileName(null)).isEmpty();
    }
}
