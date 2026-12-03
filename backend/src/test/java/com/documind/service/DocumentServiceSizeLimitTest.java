package com.documind.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.documind.dto.DocumentUploadCommand;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 20MB 경계값(D-75: "초과"만 거부)을 실제 20MB 바이트 없이 확인하기 위해 한도를 1KB로 낮춰 검사한다.
 * 한도 값은 설정에서 읽으므로 20MB에서도 같은 비교식이 적용된다.
 */
@SpringBootTest(properties = "documind.upload.max-file-size=1KB")
@Transactional
class DocumentServiceSizeLimitTest {

    private static final int LIMIT = 1024;

    @Autowired
    private DocumentService documentService;

    @Test
    void upload_한도와같은크기는_허용한다() {
        assertThat(documentService.upload(command(LIMIT)).id()).isNotNull();
    }

    @Test
    void upload_한도를_1바이트넘으면_FILE_TOO_LARGE() {
        assertThatThrownBy(() -> documentService.upload(command(LIMIT + 1)))
                .isInstanceOf(DocuMindException.class)
                .extracting(exception -> ((DocuMindException) exception).getErrorCode())
                .isEqualTo(ErrorCode.FILE_TOO_LARGE);
    }

    private DocumentUploadCommand command(int size) {
        byte[] content = new byte[size];
        Arrays.fill(content, (byte) 'a');
        return new DocumentUploadCommand("size.txt", content, null, null, List.of());
    }
}
