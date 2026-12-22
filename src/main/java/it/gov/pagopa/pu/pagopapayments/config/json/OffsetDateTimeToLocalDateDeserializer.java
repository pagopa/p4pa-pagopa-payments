package it.gov.pagopa.pu.pagopapayments.config.json;

import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Configuration
public class OffsetDateTimeToLocalDateDeserializer extends ValueDeserializer<LocalDate> {
  @Override
  public LocalDate deserialize(JsonParser p, DeserializationContext ctxt) {
    return parse(p.getValueAsString());
  }

  public static LocalDate parse(String dateString) {
    if (StringUtils.isBlank(dateString)) {
      return null;
    }

    if (dateString.contains("T")) {
      LocalDateTime localDateTime = OffsetDateTimeToLocalDateTimeDeserializer.parse(dateString);

      return localDateTime.toLocalDate();
    }

    return LocalDate.parse(dateString);
  }
}
