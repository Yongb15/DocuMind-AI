package com.documind.repository;

import com.documind.domain.Document;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.Collection;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * 문서 검색 조건 (D-37, D-92). 조건이 null이면 적용하지 않고, 적용된 조건은 AND로 결합한다.
 */
public final class DocumentSpecifications {

    private static final char LIKE_ESCAPE = '\\';

    private DocumentSpecifications() {
    }

    /** 제목 부분 일치 또는 요약 키워드가 일치한 문서 id 목록에 포함. */
    public static Specification<Document> titleContainsOrIdIn(String keyword, Collection<Long> keywordMatchedIds) {
        return (root, query, builder) -> {
            String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
            var titleMatches = builder.like(builder.lower(root.get("title")), pattern, LIKE_ESCAPE);
            if (keywordMatchedIds.isEmpty()) {
                return titleMatches;
            }
            return builder.or(titleMatches, root.get("id").in(keywordMatchedIds));
        };
    }

    public static Specification<Document> hasCategory(Long categoryId) {
        return (root, query, builder) -> builder.equal(root.get("category").get("id"), categoryId);
    }

    /** 태그 조인을 본 쿼리에 걸면 페이지 계산이 어긋나므로 EXISTS 서브쿼리로 거른다. */
    public static Specification<Document> hasTag(Long tagId) {
        return (root, query, builder) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Document> tagged = subquery.from(Document.class);
            Join<Object, Object> tags = tagged.join("tags");
            subquery.select(tagged.get("id"))
                    .where(builder.equal(tagged.get("id"), root.get("id")), builder.equal(tags.get("id"), tagId));
            return builder.exists(subquery);
        };
    }

    /** 검색어의 %, _ 를 와일드카드가 아닌 글자 그대로 찾도록 이스케이프한다 (TC-F04-E04). */
    static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
