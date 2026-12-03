package com.documind.extraction;

/**
 * 추출 단위 하나. PDF는 page, TXT는 paragraph만 채운다 (D-22).
 */
public record TextSegment(Integer page, Integer paragraph, String text) {

    public static TextSegment ofPage(int page, String text) {
        return new TextSegment(page, null, text);
    }

    public static TextSegment ofParagraph(int paragraph, String text) {
        return new TextSegment(null, paragraph, text);
    }
}
