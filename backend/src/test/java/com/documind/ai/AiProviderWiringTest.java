package com.documind.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.documind.config.DocuMindProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.client.RestClientAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** documind.ai.provider 설정만으로 Mock ↔ Ollama가 바뀌는지 확인한다 (NFR-04, D-51). */
class AiProviderWiringTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                    HttpMessageConvertersAutoConfiguration.class, RestClientAutoConfiguration.class))
            .withUserConfiguration(AiConfig.class)
            .withPropertyValues(
                    "documind.upload.max-file-size=20MB",
                    "documind.chunk.max-length=800",
                    "documind.search.top-k=5",
                    "documind.summary.max-input-length=6000",
                    "documind.ai.base-url=http://localhost:11434",
                    "documind.ai.timeout=60s");

    @Test
    void provider가_mock이면_MockAiProvider만_등록된다() {
        // 실제 앱은 application.yml 기본값이 mock이다. 여기서는 yml이 없으므로 직접 넣는다(provider는 @NotBlank)
        runner.withPropertyValues("documind.ai.provider=mock").run(context -> {
            assertThat(context).hasSingleBean(AiProvider.class);
            assertThat(context.getBean(AiProvider.class)).isInstanceOf(MockAiProvider.class);
        });
    }

    @Test
    void provider가_ollama이고_model이있으면_OllamaAdapter만_등록된다() {
        runner.withPropertyValues("documind.ai.provider=ollama", "documind.ai.model=test-model:1b").run(context -> {
            assertThat(context).hasSingleBean(AiProvider.class);
            assertThat(context.getBean(AiProvider.class)).isInstanceOf(OllamaAdapter.class);
            assertThat(context.getBean(AiProvider.class).modelName()).isEqualTo("test-model:1b");
        });
    }

    @Test
    void provider가_ollama인데_model이없으면_기동이_실패하고_이유를_알려준다() {
        runner.withPropertyValues("documind.ai.provider=ollama", "documind.ai.model=").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("DOCUMIND_AI_MODEL");
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(DocuMindProperties.class)
    @Import({MockAiProvider.class, OllamaAdapter.class})
    static class AiConfig {
    }
}
