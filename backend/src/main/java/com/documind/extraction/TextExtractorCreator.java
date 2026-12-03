package com.documind.extraction;

import com.documind.domain.FileType;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import java.io.InputStream;

/**
 * Factory Method의 Creator (05 설명서 1절, D-13).
 * 형식이 늘어도 하위 Creator만 추가하면 되고, "빈 텍스트 거부" 같은 공통 흐름은 여기 한 곳에 둔다.
 */
public abstract class TextExtractorCreator {

    public abstract FileType supports();

    /** 팩토리 메서드: 형식에 맞는 추출기를 만든다. */
    protected abstract TextExtractor createExtractor();

    public ExtractedText extract(InputStream in) {
        TextExtractor extractor = createExtractor();
        ExtractedText text = extractor.extract(in);
        if (text.isBlank()) {
            throw new DocuMindException(ErrorCode.EMPTY_DOCUMENT);
        }
        return text;
    }
}
