package com.documind.ai;

import java.util.regex.Pattern;

/**
 * 프롬프트 안의 구조 표식. AiProvider가 문자열 하나만 받으므로(04 ISP),
 * MockAiProvider가 작업 종류와 후보 Chunk를 알아내려면 PromptBuilder와 같은 표식을 공유해야 한다 (CODE_REPORT A-1·A-2).
 */
public final class PromptMarkers {

    public static final String TASK_QNA = "[TASK=QNA]";
    public static final String TASK_SUMMARY = "[TASK=SUMMARY]";
    public static final String CHUNK_END = "[/CHUNK]";
    public static final String TEXT_START = "[TEXT]";
    public static final String TEXT_END = "[/TEXT]";

    /** [CHUNK id=12] 줄 다음부터 [/CHUNK] 줄 전까지가 원문이다. */
    public static final Pattern CHUNK_PATTERN =
            Pattern.compile("\\[CHUNK id=(\\d+)]\\R(.*?)\\R\\[/CHUNK]", Pattern.DOTALL);

    public static final Pattern TEXT_PATTERN =
            Pattern.compile("\\[TEXT]\\R(.*?)\\R\\[/TEXT]", Pattern.DOTALL);

    private PromptMarkers() {
    }

    public static String chunkStart(long chunkId) {
        return "[CHUNK id=" + chunkId + "]";
    }
}
