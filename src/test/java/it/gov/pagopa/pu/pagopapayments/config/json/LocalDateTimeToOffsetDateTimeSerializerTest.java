package it.gov.pagopa.pu.pagopapayments.config.json;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import tools.jackson.core.JsonGenerator;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

class LocalDateTimeToOffsetDateTimeSerializerTest {

  private final LocalDateTimeToOffsetDateTimeSerializer serializer = new LocalDateTimeToOffsetDateTimeSerializer();

  @Test
  void whenDeserializeThenCallHandler(){
    try(MockedStatic<LocalDateTimeToOffsetDateTimeSerializer> serializerStatic = Mockito.mockStatic(LocalDateTimeToOffsetDateTimeSerializer.class)){
      LocalDateTime value = LocalDateTime.now();
      OffsetDateTime expectedResult = OffsetDateTime.now();
      JsonGenerator gen = Mockito.mock(JsonGenerator.class);

      serializerStatic.when(()-> LocalDateTimeToOffsetDateTimeSerializer.convertToOffsetDateTime(value))
          .thenReturn(expectedResult);

      serializer.serialize(value, gen, null);

      Mockito.verify(gen)
        .writeString(expectedResult.toString());
    }
  }

  @Test
  void givenNullWhenDeserializeThenDoNothing(){
    JsonGenerator gen = Mockito.mock(JsonGenerator.class);

    serializer.serialize(null, gen, null);

    Mockito.verifyNoInteractions(gen);
  }
}
