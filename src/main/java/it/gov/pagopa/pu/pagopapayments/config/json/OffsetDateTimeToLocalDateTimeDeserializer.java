package it.gov.pagopa.pu.pagopapayments.config.json;

import it.gov.pagopa.pu.pagopapayments.utils.Constants;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;


@Configuration
public class OffsetDateTimeToLocalDateTimeDeserializer extends ValueDeserializer<LocalDateTime> {

  @Override
  public LocalDateTime deserialize(JsonParser p, DeserializationContext ctxt) {
    return parse(p.getValueAsString());
  }

  public static LocalDateTime parse(String dateString) {
    if(dateString.contains("+") || dateString.endsWith("Z")){
      return OffsetDateTime.parse(dateString).atZoneSameInstant(Constants.ZONEID).toLocalDateTime();
    } else {
      return LocalDateTime.parse(dateString);
    }
  }
}

