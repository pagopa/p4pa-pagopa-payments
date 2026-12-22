package it.gov.pagopa.pu.pagopapayments.config.json;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import tools.jackson.core.JsonParser;

import java.time.LocalDateTime;

class OffsetDateTimeToLocalDateTimeDeserializerTest {

  private final OffsetDateTimeToLocalDateTimeDeserializer deserializer = new OffsetDateTimeToLocalDateTimeDeserializer();

  @Test
  void whenDeserializeThenCallHandler(){
    try(MockedStatic<OffsetDateTimeToLocalDateTimeDeserializer> deserializerStatic = Mockito.mockStatic(OffsetDateTimeToLocalDateTimeDeserializer.class)){
      LocalDateTime expectedResult = LocalDateTime.now();
      JsonParser jsonParser = Mockito.mock(JsonParser.class);

      deserializerStatic.when(()-> OffsetDateTimeToLocalDateTimeDeserializer.parse("dateString"))
          .thenReturn(expectedResult);
      Mockito.when(jsonParser.getValueAsString())
        .thenReturn("dateString");

      LocalDateTime result = deserializer.deserialize(jsonParser, null);

      Assertions.assertSame(expectedResult, result);
    }
  }
}
