package mlakir.aura.exception;

import java.time.*;

import org.springframework.http.*;

public class AuraExceptionMapper {

    private final AuraExceptionProperties properties;

    public AuraExceptionMapper(AuraExceptionProperties properties) {
        this.properties = properties;
    }

    public AuraException map(IllegalArgumentException cause) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Запрос некорректен, поскольку выбранные параметры "
            + "указаны неверно или произошла функциональная ошибка.");
        problemDetail.setType(properties.getDefaultType());
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("message", cause.getMessage());

        return new AuraException(HttpStatus.BAD_REQUEST, problemDetail);
    }

}
