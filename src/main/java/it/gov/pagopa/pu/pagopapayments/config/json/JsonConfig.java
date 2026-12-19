package it.gov.pagopa.pu.pagopapayments.config.json;

import com.fasterxml.jackson.annotation.JsonInclude;
import it.gov.pagopa.pu.pagopapayments.utils.Constants;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

@Configuration
@EnableSpringDataWebSupport
public class JsonConfig {

  @Bean
  @Scope(BeanDefinition.SCOPE_PROTOTYPE)
  public JsonMapper.Builder objectMapperJackson3Builder() {
    return JsonMapper.builder()
      .addModule(configureJackson3DateTimeModule())
      .configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false)
      .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
      .changeDefaultPropertyInclusion(incl -> incl.withValueInclusion(JsonInclude.Include.NON_NULL))
      .defaultTimeZone(Constants.DEFAULT_TIMEZONE)
      .addHandler(new JsonDeserializationProblemHandler());
  }

  @Bean
  public JsonMapper objectMapperJackson3() {
    return objectMapperJackson3Builder().build();
  }

  /**
   * openApi is documenting LocalDateTime as date-time, which is interpreted as an OffsetDateTime by openApiGenerator
   */
  private static JacksonModule configureJackson3DateTimeModule() {
    return new SimpleModule()
      .addSerializer(LocalDateTime.class, new LocalDateTimeToOffsetDateTimeSerializer())
      .addDeserializer(LocalDateTime.class, new OffsetDateTimeToLocalDateTimeDeserializer())
      .addDeserializer(OffsetDateTime.class, new LocalDateTimeToOffsetDateTimeDeserializer())
      .addDeserializer(LocalDate.class, new OffsetDateTimeToLocalDateDeserializer());
  }
}
