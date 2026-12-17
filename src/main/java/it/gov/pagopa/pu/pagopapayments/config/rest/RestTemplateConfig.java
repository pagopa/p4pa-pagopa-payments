package it.gov.pagopa.pu.pagopapayments.config.rest;

import it.gov.pagopa.pu.pagopapayments.performancelogger.RestInvokePerformanceLogger;
import it.gov.pagopa.pu.pagopapayments.utils.HttpUtils;
import it.gov.pagopa.pu.pagopapayments.utils.SecurityUtils;
import jakarta.annotation.Nonnull;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.boot.restclient.autoconfigure.RestTemplateBuilderConfigurer;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.DefaultResponseErrorHandler;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResponseErrorHandler;

import java.io.IOException;
import java.net.URI;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class RestTemplateConfig {

  @Bean
  @ConfigurationProperties(prefix = "rest.defaults")
  public HttpClientConfig defaultHttpClientConfig(){
    return new HttpClientConfig();
  }

  @Bean
  public RestTemplateBuilder restTemplateBuilder(
          @Value("${spring.application.name}") String applicationName,
          RestTemplateBuilderConfigurer configurer, HttpClientConfig defaultHttpClientConfig, SslBundles sslBundles) {
    return configurer.configure(new RestTemplateBuilder())
      .additionalInterceptors(new RestInvokePerformanceLogger(applicationName))
      .additionalInterceptors(new QueryParamsPlusEncoderInterceptor())
      .requestFactoryBuilder(HttpUtils.buildPooledConnection(defaultHttpClientConfig, DefaultClientTlsStrategy.createSystemDefault()));
  }

    public static ResponseErrorHandler bodyPrinterWhenError(String applicationName) {
        final Logger errorBodyLogger = LoggerFactory.getLogger("REST_INVOKE." + applicationName);
        return new DefaultResponseErrorHandler() {
            @Override
            protected void handleError(@Nonnull ClientHttpResponse response, @Nonnull HttpStatusCode statusCode,
                                       URI url, HttpMethod method) throws IOException {
                try {
                    super.handleError(response, statusCode, url, method);
                } catch (HttpStatusCodeException ex) {
                    String bodyString = ex.getResponseBodyAsString();
                    errorBodyLogger.info("{} {} Returned status {}: {}",
                        method,
                        SecurityUtils.removePiiFromURI(url),
                        ex.getStatusCode(),
                        bodyString.replace("\n", "").replace("\r", ""));
                    throw ex;
                }
            }
        };
    }
}
