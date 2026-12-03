package com.documind.extraction;

import com.documind.domain.FileType;
import org.springframework.stereotype.Component;

@Component
public class PdfExtractorCreator extends TextExtractorCreator {

    @Override
    public FileType supports() {
        return FileType.PDF;
    }

    @Override
    protected TextExtractor createExtractor() {
        return new PdfTextExtractor();
    }
}
