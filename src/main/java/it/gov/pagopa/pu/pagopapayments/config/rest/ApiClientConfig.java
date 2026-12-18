package it.gov.pagopa.pu.pagopapayments.config.rest;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.web.client.RestClient;

import java.util.Objects;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ApiClientConfig {
    private String baseUrl;
    private int maxAttempts;
    private long waitTimeMillis;
    private boolean printBodyWhenError;

    public RestClient buildRestClient(RestClient.Builder restClientBuilder, HttpClientErrorJsonBodyHandler<?> errorHandler) {
        Objects.requireNonNull(errorHandler, "errorHandler is required");
        return restClientBuilder
                .requestInterceptors(interceptors -> {
                    interceptors.addFirst(new TransientErrorRetryInterceptor(maxAttempts, waitTimeMillis));
                    if (printBodyWhenError) {
                        interceptors.add(new BodyPrinterWhenErrorInterceptor(errorHandler.getApplicationName()));
                    }
                })
                .defaultStatusHandler(HttpClientErrorJsonBodyHandler.HANDLED_STATUS, errorHandler)
                .build();
    }
}
