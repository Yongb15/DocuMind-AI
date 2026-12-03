package com.documind.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextChunkerTest {

    private static final int MAX_LENGTH = 100;
    private final TextChunker textChunker = new TextChunker(MAX_LENGTH);

    @Test
    void split_최대길이이하면_한조각이고_위치가유지된다() {
        // given
        ExtractedText text = new ExtractedText(List.of(TextSegment.ofPage(3, "a".repeat(MAX_LENGTH))));

        // when
        List<ChunkDraft> drafts = textChunker.split(text);

        // then
        assertThat(drafts).hasSize(1);
        assertThat(drafts.get(0).page()).isEqualTo(3);
        assertThat(drafts.get(0).paragraph()).isNull();
        assertThat(drafts.get(0).text()).hasSize(MAX_LENGTH);
    }

    @Test
    void split_최대길이를_1자넘으면_두조각이고_모든조각이_최대길이이하다() {
        // given: 공백도 문장 끝도 없는 경계값
        ExtractedText text = new ExtractedText(List.of(TextSegment.ofParagraph(1, "가".repeat(MAX_LENGTH + 1))));

        // when
        List<ChunkDraft> drafts = textChunker.split(text);

        // then: 원문 글자 수가 보존되고 강제로 최대 길이에서 잘린다
        assertThat(drafts).extracting(ChunkDraft::text).containsExactly("가".repeat(MAX_LENGTH), "가");
        assertThat(drafts).allSatisfy(draft -> assertThat(draft.paragraph()).isEqualTo(1));
    }

    @Test
    void split_문장끝이있으면_문장끝에서자른다() {
        // given: 70자 문장 + 마침표 + 공백 + 50자
        String first = "가".repeat(69) + ".";
        String second = "나".repeat(50);
        ExtractedText text = new ExtractedText(List.of(TextSegment.ofPage(1, first + " " + second)));

        // when
        List<ChunkDraft> drafts = textChunker.split(text);

        // then
        assertThat(drafts).extracting(ChunkDraft::text).containsExactly(first, second);
    }

    @Test
    void split_문장끝이없으면_마지막공백에서잘라_단어를보존한다() {
        // given: "단어 " 반복 → 공백 위치에서 잘려야 한다
        String body = "단어12 ".repeat(30).strip();
        ExtractedText text = new ExtractedText(List.of(TextSegment.ofPage(1, body)));

        // when
        List<ChunkDraft> drafts = textChunker.split(text);

        // then
        assertThat(drafts).hasSizeGreaterThan(1);
        assertThat(drafts).allSatisfy(draft -> {
            assertThat(draft.text().length()).isLessThanOrEqualTo(MAX_LENGTH);
            assertThat(draft.text()).doesNotStartWith(" ").endsWith("단어12");
        });
        String rejoined = String.join(" ", drafts.stream().map(ChunkDraft::text).toList());
        assertThat(rejoined).isEqualTo(body);
    }

    @Test
    void split_여러단위의_순번은_1부터이어지고_빈단위는건너뛴다() {
        // given
        ExtractedText text = new ExtractedText(List.of(
                TextSegment.ofParagraph(1, "첫 문단"),
                TextSegment.ofParagraph(2, "   "),
                TextSegment.ofParagraph(3, "셋째 " + "다".repeat(MAX_LENGTH))));

        // when
        List<ChunkDraft> drafts = textChunker.split(text);

        // then
        assertThat(drafts).extracting(ChunkDraft::sequence).containsExactly(1, 2, 3);
        assertThat(drafts).extracting(ChunkDraft::paragraph).containsExactly(1, 3, 3);
    }

    @Test
    void split_서로게이트쌍을_반으로자르지않는다() {
        // given: 99자 + 이모지(2 char) → 100번째 위치가 서로게이트 쌍 중간
        String body = "a".repeat(MAX_LENGTH - 1) + "😀" + "b";
        ExtractedText text = new ExtractedText(List.of(TextSegment.ofPage(1, body)));

        // when
        List<ChunkDraft> drafts = textChunker.split(text);

        // then
        assertThat(drafts.get(0).text()).isEqualTo("a".repeat(MAX_LENGTH - 1));
        assertThat(drafts.get(1).text()).isEqualTo("😀b");
    }
}
