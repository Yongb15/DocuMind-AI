package com.documind.extraction;

import java.io.InputStream;

/**
 * Factory Method의 Product이자 PDF 라이브러리 Adapter의 Target (05 설명서 1·3절).
 * 형식별 오류(손상된 파일, 인코딩 오류)는 DocuMindException으로 던진다.
 */
public interface TextExtractor {

    ExtractedText extract(InputStream in);
}
