package com.documind.extraction;

import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * TXT를 빈 줄 기준 문단으로 나눈다 (D-22). 문단 번호는 1부터, 제목 덩어리도 문단으로 세고
 * 공백·탭만 있는 줄은 빈 줄로 본다 (D-77). 인코딩은 UTF-8만 허용한다 (D-20, D-75).
 */
public class TxtTextExtractor implements TextExtractor {

    private static final char BOM = 0xFEFF;
    private static final Pattern BLANK_LINE = Pattern.compile("\\n[ \\t\\u3000]*\\n");

    @Override
    public ExtractedText extract(InputStream in) {
        String text = decodeUtf8(in);
        if (!text.isEmpty() && text.charAt(0) == BOM) {
            text = text.substring(1);
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');

        List<TextSegment> segments = new ArrayList<>();
        int paragraph = 0;
        for (String block : BLANK_LINE.split(normalized)) {
            String paragraphText = block.strip();
            if (!paragraphText.isEmpty()) {
                paragraph++;
                segments.add(TextSegment.ofParagraph(paragraph, paragraphText));
            }
        }
        return new ExtractedText(segments);
    }

    private String decodeUtf8(InputStream in) {
        // 기본 디코더는 잘못된 바이트를 '?'로 바꿔 조용히 깨진 글자를 저장하므로, 오류로 보고하게 한다
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            return decoder.decode(ByteBuffer.wrap(in.readAllBytes())).toString();
        } catch (IOException exception) {
            // UTF-8이 아닌 바이트(CharacterCodingException)도 IOException이라 함께 UNREADABLE_FILE로 처리한다
            throw new DocuMindException(ErrorCode.UNREADABLE_FILE, ErrorCode.UNREADABLE_FILE.getDefaultMessage(), exception);
        }
    }
}
