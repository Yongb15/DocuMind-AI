package com.documind.extraction;

import java.util.List;

public record ExtractedText(List<TextSegment> segments) {

    public ExtractedText {
        segments = List.copyOf(segments);
    }

    /** 스캔 이미지 PDF처럼 글자가 하나도 없으면 true. */
    public boolean isBlank() {
        return segments.stream().allMatch(segment -> segment.text().isBlank());
    }
}
