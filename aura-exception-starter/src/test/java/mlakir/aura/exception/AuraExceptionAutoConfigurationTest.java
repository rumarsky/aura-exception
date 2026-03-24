package mlakir.aura.exception;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.boot.autoconfigure.validation.*;
import org.springframework.boot.test.context.runner.*;
import org.springframework.context.annotation.*;
import org.springframework.http.*;

class AuraExceptionAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withConfiguration(
            AutoConfigurations.of(
                ValidationAutoConfiguration.class,
                AuraExceptionAutoConfiguration.class
            )
        );

    private final WebApplicationContextRunner webContextRunner = new WebApplicationContextRunner()
        .withConfiguration(
            AutoConfigurations.of(
                ValidationAutoConfiguration.class,
                AuraExceptionAutoConfiguration.class
            )
        );

    @Test
    void shouldNotLoadInNonWebApplication() {
        contextRunner.run(context -> {
            assertThat(context).doesNotHaveBean(AuraExceptionHandler.class);
            assertThat(context).doesNotHaveBean(AuraExceptionMapper.class);
        });
    }

    @Test
    void shouldLoadDefaultBeansInServletApplication() {
        webContextRunner.run(context -> {
            assertThat(context).hasSingleBean(AuraExceptionHandler.class);
            assertThat(context).hasSingleBean(AuraExceptionMapper.class);
            assertThat(context).hasSingleBean(AuraProblemDetailFactory.class);
            assertThat(context).hasSingleBean(AuraExceptionProperties.class);
        });
    }

    @Test
    void shouldAllowMapperOverride() {
        webContextRunner
            .withUserConfiguration(CustomMapperConfiguration.class)
            .run(context -> {
                AuraExceptionMapper mapper = context.getBean(AuraExceptionMapper.class);
                ProblemDetail problemDetail = mapper.map(new IllegalArgumentException("boom")).getBody();

                assertThat(problemDetail.getDetail()).isEqualTo("custom");
            });
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomMapperConfiguration {

        @Bean
        AuraExceptionMapper auraExceptionMapper(AuraExceptionProperties properties) {
            return new AuraExceptionMapper(properties) {
                @Override
                public AuraException map(IllegalArgumentException cause) {
                    ProblemDetail problemDetail =
                        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "custom");
                    return new AuraException(HttpStatus.BAD_REQUEST, problemDetail);
                }
            };
        }
    }

}
