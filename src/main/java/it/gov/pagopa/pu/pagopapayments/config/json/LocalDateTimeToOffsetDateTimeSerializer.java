package it.gov.pagopa.pu.pagopapayments.config.json;

import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Configuration
public class LocalDateTimeToOffsetDateTimeSerializer extends ValueSerializer<LocalDateTime> {

  @Override
  public void serialize(LocalDateTime value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
    if(value!=null) {
      gen.writeString(convertToOffsetDateTime(value).toString());
    }
  }

  public static OffsetDateTime convertToOffsetDateTime(LocalDateTime value) {
    return value.atZone(ZoneId.systemDefault()).toOffsetDateTime();
  }
}

