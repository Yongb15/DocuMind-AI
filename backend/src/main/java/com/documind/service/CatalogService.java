package com.documind.service;

import com.documind.domain.Category;
import com.documind.domain.Tag;
import com.documind.dto.NamedItemResponse;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.repository.CategoryRepository;
import com.documind.repository.TagRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분류·태그 등록과 목록 (F-04-01, F-04-02). 삭제·이름 변경은 MVP 범위 밖이다 (D-76).
 */
@Service
public class CatalogService {

    public static final int MAX_NAME_LENGTH = 50;

    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;

    public CatalogService(CategoryRepository categoryRepository, TagRepository tagRepository) {
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
    }

    @Transactional(readOnly = true)
    public List<NamedItemResponse> getCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(NamedItemResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<NamedItemResponse> getTags() {
        return tagRepository.findAllByOrderByNameAsc().stream().map(NamedItemResponse::from).toList();
    }

    @Transactional
    public NamedItemResponse createCategory(String rawName) {
        String name = normalizeName(rawName);
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DocuMindException(ErrorCode.CATEGORY_DUPLICATE);
        }
        try {
            return NamedItemResponse.from(categoryRepository.saveAndFlush(new Category(name)));
        } catch (DataIntegrityViolationException exception) {
            // 동시에 같은 이름이 들어온 경우 DB UNIQUE 제약이 막는다
            throw new DocuMindException(ErrorCode.CATEGORY_DUPLICATE, ErrorCode.CATEGORY_DUPLICATE.getDefaultMessage(),
                    exception);
        }
    }

    @Transactional
    public NamedItemResponse createTag(String rawName) {
        String name = normalizeName(rawName);
        if (tagRepository.existsByNameIgnoreCase(name)) {
            throw new DocuMindException(ErrorCode.TAG_DUPLICATE);
        }
        try {
            return NamedItemResponse.from(tagRepository.saveAndFlush(new Tag(name)));
        } catch (DataIntegrityViolationException exception) {
            throw new DocuMindException(ErrorCode.TAG_DUPLICATE, ErrorCode.TAG_DUPLICATE.getDefaultMessage(), exception);
        }
    }

    private String normalizeName(String rawName) {
        String name = rawName == null ? "" : rawName.strip();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new DocuMindException(ErrorCode.INVALID_REQUEST,
                    "이름은 공백을 제외하고 1~" + MAX_NAME_LENGTH + "자로 입력해 주세요.");
        }
        return name;
    }
}
