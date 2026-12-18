package it.gov.pagopa.pu.pagopapayments.config.rest;

import it.gov.pagopa.pu.pagopapayments.performancelogger.RestInvokePerformanceLogger;
import it.gov.pagopa.pu.pagopapayments.utils.HttpUtils;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
public class RestClientConfig {

  @Bean
  @ConfigurationProperties(prefix = "rest.defaults")
  public HttpClientConfig defaultHttpClientConfig(){
    return new HttpClientConfig();
  }

  @Bean
  @Scope(BeanDefinition.SCOPE_PROTOTYPE)
  public RestClient.Builder restClientBuilder(
          @Value("${spring.application.name}") String applicationName,
          RestClientBuilderConfigurer configurer, HttpClientConfig defaultHttpClientConfig) {
    return configurer.configure(RestClient.builder())
      .bufferContent((uri, method) -> true)
      .requestFactory(HttpUtils.buildPooledConnection(defaultHttpClientConfig, DefaultClientTlsStrategy.createSystemDefault()).build())
      .requestInterceptor(new RestInvokePerformanceLogger(applicationName))
      .requestInterceptor(new QueryParamsPlusEncoderInterceptor());
  }
}
