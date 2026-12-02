package com.documind;

import static org.assertj.core.api.Assertions.assertThat;

import com.documind.ai.AiProvider;
import com.documind.ai.MockAiProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DocuMindApplicationTests {

    @Autowired
    private AiProvider aiProvider;

    @Test
    void contextLoads_기본설정이면_MockAiProvider가_주입된다() {
        assertThat(aiProvider).isInstanceOf(MockAiProvider.class);
        assertThat(aiProvider.modelName()).isEqualTo("mock");
    }
}
