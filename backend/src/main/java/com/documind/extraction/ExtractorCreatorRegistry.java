package com.documind.extraction;

import com.documind.domain.FileType;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 파일 형식 → Creator 매핑 (D-13). Spring이 Creator 빈 목록을 넣어 주므로
 * 새 형식을 추가해도 이 클래스와 DocumentService는 수정하지 않는다 (04 OCP 개선).
 */
@Component
public class ExtractorCreatorRegistry {

    private final Map<FileType, TextExtractorCreator> creators = new EnumMap<>(FileType.class);

    public ExtractorCreatorRegistry(List<TextExtractorCreator> creatorList) {
        for (TextExtractorCreator creator : creatorList) {
            TextExtractorCreator previous = creators.put(creator.supports(), creator);
            if (previous != null) {
                throw new IllegalStateException("같은 형식의 Creator가 두 개 등록되었습니다: " + creator.supports());
            }
        }
    }

    public TextExtractorCreator creatorFor(FileType type) {
        TextExtractorCreator creator = creators.get(type);
        if (creator == null) {
            throw new DocuMindException(ErrorCode.UNSUPPORTED_FILE_TYPE);
        }
        return creator;
    }
}
