package mlakir.aura.exception;

import jakarta.annotation.*;
import lombok.extern.slf4j.*;
import org.springframework.boot.autoconfigure.condition.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.boot.autoconfigure.web.servlet.*;
import org.springframework.boot.context.properties.*;
import org.springframework.boot.web.servlet.error.*;
import org.springframework.context.annotation.*;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.mvc.method.annotation.*;

@Slf4j
@AutoConfiguration
@AutoConfigureAfter(WebMvcAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({
    DispatcherServlet.class,
    ResponseEntityExceptionHandler.class,
    ErrorAttributes.class
})
@EnableConfigurationProperties(AuraExceptionProperties.class)
@Import(MessageSourceConfig.class)
public class AuraExceptionAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public AuraExceptionMapper auraExceptionMapper(AuraExceptionProperties properties) {
        return new AuraExceptionMapper(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuraProblemDetailFactory auraProblemDetailFactory(AuraExceptionProperties properties) {
        return new AuraProblemDetailFactory(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuraExceptionHandler auraExceptionHandler(
        AuraExceptionMapper mapper,
        AuraProblemDetailFactory problemDetailFactory
    ) {
        return new AuraExceptionHandler(mapper, problemDetailFactory);
    }

    @PostConstruct
    public void init() {
        log.debug("aura-exception-starter initialized");
    }

}
