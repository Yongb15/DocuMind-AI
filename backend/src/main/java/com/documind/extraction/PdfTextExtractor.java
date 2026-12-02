package com.documind.extraction;

import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * PDFBox(Adaptee)를 TextExtractor(Target)로 감싸는 Adapter (05 설명서 3절).
 * 페이지 위치를 근거 표시에 써야 하므로 페이지마다 따로 추출한다. 페이지 번호는 1부터 (D-77).
 * 별도 시그니처 검사 없이 PDFBox 파싱 성공 여부를 내용 검사로 삼는다 (D-75).
 */
public class PdfTextExtractor implements TextExtractor {

    @Override
    public ExtractedText extract(InputStream in) {
        try (PDDocument document = Loader.loadPDF(in.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            List<TextSegment> segments = new ArrayList<>();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String pageText = stripper.getText(document).strip();
                if (!pageText.isEmpty()) {
                    segments.add(TextSegment.ofPage(page, pageText));
                }
            }
            return new ExtractedText(segments);
        } catch (IOException exception) {
            // 손상된 파일, 확장자만 .pdf인 위장 파일, 암호가 걸린 파일 모두 여기로 온다
            throw new DocuMindException(ErrorCode.UNREADABLE_FILE, ErrorCode.UNREADABLE_FILE.getDefaultMessage(),
                    exception);
        }
    }
}
