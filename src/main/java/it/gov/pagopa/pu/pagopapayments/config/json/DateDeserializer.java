package it.gov.pagopa.pu.pagopapayments.config.json;

import io.micrometer.common.util.StringUtils;
import it.gov.pagopa.pu.pagopapayments.exception.common.InvalidValueException;
import it.gov.pagopa.pu.pagopapayments.utils.ErrorCodeConstants;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class DateDeserializer extends ValueDeserializer<Date> {

  private final SimpleDateFormat italianDateFormat = new SimpleDateFormat("dd/MM/yyyy");

  @Override
  public Date deserialize(JsonParser p, DeserializationContext ctx) {
    String dateStr = p.getValueAsString();

    if (StringUtils.isBlank(dateStr) || dateStr.equals("-")) {
      return null;
    }

    try {
      return italianDateFormat.parse(dateStr);
    } catch (ParseException e) {
      throw new InvalidValueException(ErrorCodeConstants.ERROR_CODE_INVALID_DATE_FORMAT, "Unknown date format: " + dateStr);
    }
  }
}
