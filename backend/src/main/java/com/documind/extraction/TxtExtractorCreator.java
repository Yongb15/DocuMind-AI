package com.documind.extraction;

import com.documind.domain.FileType;
import org.springframework.stereotype.Component;

@Component
public class TxtExtractorCreator extends TextExtractorCreator {

    @Override
    public FileType supports() {
        return FileType.TXT;
    }

    @Override
    protected TextExtractor createExtractor() {
        return new TxtTextExtractor();
    }
}
