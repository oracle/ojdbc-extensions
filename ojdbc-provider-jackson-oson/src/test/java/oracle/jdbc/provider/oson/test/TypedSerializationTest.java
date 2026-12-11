/*
 ** Copyright (c) 2026 Oracle and/or its affiliates.
 **
 ** The Universal Permissive License (UPL), Version 1.0
 **
 ** Subject to the condition set forth below, permission is hereby granted to any
 ** person obtaining a copy of this software, associated documentation and/or data
 ** (collectively the "Software"), free of charge and under any and all copyright
 ** rights in the Software, and any and all patent rights owned or freely
 ** licensable by each licensor hereunder covering either (i) the unmodified
 ** Software as contributed to or provided by such licensor, or (ii) the Larger
 ** Works (as defined below), to deal in both
 **
 ** (a) the Software, and
 ** (b) any piece of software and/or hardware listed in the lrgrwrks.txt file if
 ** one is included with the Software (each a "Larger Work" to which the Software
 ** is contributed by such licensors),
 **
 ** without restriction, including without limitation the rights to copy, create
 ** derivative works of, display, perform, and distribute the Software and make,
 ** use, sell, offer for sale, import, export, have made, and have sold the
 ** Software and the Larger Work(s), and to sublicense the foregoing rights on
 ** either these or other terms.
 **
 ** This license is subject to the following condition:
 ** The above copyright notice and either this complete permission notice or at
 ** a minimum a reference to the UPL must be included in all copies or
 ** substantial portions of the Software.
 **
 ** THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 ** IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 ** FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 ** AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 ** LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 ** OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 ** SOFTWARE.
 */

package oracle.jdbc.provider.oson.test;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Convert;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import oracle.jdbc.provider.oson.OsonFactory;
import oracle.jdbc.provider.oson.OsonModule;
import oracle.sql.json.OracleJsonArray;
import oracle.sql.json.OracleJsonFactory;
import oracle.sql.json.OracleJsonObject;
import oracle.sql.json.OracleJsonValue;
import oracle.sql.json.OracleJsonValue.OracleJsonType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.Serializable;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests OSON serialization when Jackson writes type information with values.
 *
 * <p>With type information, a value is written as {@code ["class name", value]}.
 * Jackson does this when default typing is enabled on the {@link ObjectMapper},
 * or when a property has {@link JsonTypeInfo}.</p>
 */
class TypedSerializationTest {

  private static final OracleJsonFactory JSON_FACTORY = new OracleJsonFactory();

  /**
   * Classes that may be read back from type information.
   */
  private static final PolymorphicTypeValidator TYPE_VALIDATOR =
      BasicPolymorphicTypeValidator.builder()
          .allowIfSubType("java.")
          .allowIfSubType(byte[].class)
          .allowIfSubType(Color.class)
          .build();

  /**
   * Tests that a value is written with its class name, and that the value is
   * stored as a native OSON type.
   */
  @ParameterizedTest(name = "{0} is stored as {2}")
  @MethodSource("values")
  void typedValueIsStoredAsNativeOsonType(String name, Object value, OracleJsonType expectedType)
      throws IOException {
    OracleJsonObject oson = writeOson(typedMapper(), map(value));

    OracleJsonValue stored = typedValue(oson, "value", value.getClass());

    assertEquals(expectedType, stored.getOracleJsonType());
  }

  /**
   * Tests that a value written with its class name is read back with the same
   * type and value.
   */
  @ParameterizedTest(name = "{0} is read back")
  @MethodSource("roundTripValues")
  void typedValueIsReadBack(String name, Object value) throws IOException {
    ObjectMapper mapper = typedMapper();
    byte[] oson = mapper.writeValueAsBytes(map(value));

    Object read = mapper.readValue(oson, HashMap.class).get("value");

    assertEquals(value.getClass(), read.getClass());
    if (value instanceof byte[]) {
      assertArrayEquals((byte[]) value, (byte[]) read);
    } else {
      assertEquals(value, read);
    }
  }

  private static Stream<Arguments> values() {
    return Stream.of(
        Arguments.of("BigInteger", new BigInteger("123456789012345678901234567890"), OracleJsonType.DECIMAL),
        Arguments.of("Period", Period.of(1, 2, 0), OracleJsonType.INTERVALYM),
        Arguments.of("byte[]", new byte[] {1, 2, 3}, OracleJsonType.BINARY),
        Arguments.of("Enum", Color.GREEN, OracleJsonType.DECIMAL),
        Arguments.of("LocalDate", LocalDate.of(2026, 1, 15), OracleJsonType.DATE),
        Arguments.of("LocalDateTime", LocalDateTime.of(2026, 1, 15, 10, 30), OracleJsonType.TIMESTAMP),
        Arguments.of("OffsetDateTime", OffsetDateTime.of(2026, 1, 15, 10, 30, 0, 0, ZoneOffset.UTC),
            OracleJsonType.TIMESTAMPTZ),
        Arguments.of("Duration", Duration.ofMinutes(90), OracleJsonType.INTERVALDS),
        Arguments.of("Year", Year.of(2026), OracleJsonType.DECIMAL),
        Arguments.of("Date", Date.from(Instant.parse("2026-01-15T10:30:00Z")), OracleJsonType.TIMESTAMP));
  }

  /**
   * Values used by {@link #typedValueIsReadBack}. Each value is written with
   * its class name, read back, and compared with the original value.
   *
   * @return the name and the value of each case
   */
  private static Stream<Arguments> roundTripValues() {
    return Stream.of(
        Arguments.of("BigInteger", new BigInteger("123456789012345678901234567890")),
        Arguments.of("Period", Period.of(1, 2, 0)),
        Arguments.of("byte[]", new byte[] {1, 2, 3}),
        Arguments.of("Enum", Color.GREEN),
        Arguments.of("LocalDate", LocalDate.of(2026, 1, 15)),
        Arguments.of("LocalDateTime", LocalDateTime.of(2026, 1, 15, 10, 30)),
        Arguments.of("OffsetDateTime", OffsetDateTime.of(2026, 1, 15, 10, 30, 0, 0, ZoneOffset.UTC)),
        Arguments.of("Duration", Duration.ofMinutes(90)),
        Arguments.of("Year", Year.of(2026)),
        Arguments.of("UUID", UUID.fromString("123e4567-e89b-12d3-a456-426614174000")),
        Arguments.of("Timestamp", Timestamp.valueOf("2026-01-15 10:30:00")),
        Arguments.of("java.sql.Date", java.sql.Date.valueOf("2026-01-15")));
  }


  /**
   * Tests an enum property stored as its name.
   */
  @Test
  void typedEnumAsString() throws IOException {
    OracleJsonObject oson = writeOson(osonMapper(), new EnumAsString());

    OracleJsonValue stored = typedValue(oson, "color", Color.class);

    assertEquals("GREEN", stored.asJsonString().getString());
  }

  /**
   * Tests an enum property stored as its ordinal.
   */
  @Test
  void typedEnumAsOrdinal() throws IOException {
    OracleJsonObject oson = writeOson(osonMapper(), new EnumAsOrdinal());

    OracleJsonValue stored = typedValue(oson, "color", Color.class);

    assertEquals(Color.GREEN.ordinal(), stored.asJsonDecimal().intValue());
  }

  /**
   * Tests a property of a custom {@link Serializable} type.
   */
  @Test
  void typedSerializableProperty() throws IOException {
    OracleJsonObject oson = writeOson(osonMapper(), new SerializableProperty());

    OracleJsonValue stored = typedValue(oson, "money", Money.class);

    assertEquals(OracleJsonType.BINARY, stored.getOracleJsonType());
  }

  /**
   * Tests a property with {@code @Convert}.
   */
  @Test
  void typedConvertedProperty() throws IOException {
    OracleJsonObject oson = writeOson(osonMapper(), new ConvertedProperty());

    OracleJsonValue stored = typedValue(oson, "money", Money.class);

    assertEquals("EUR:150", stored.asJsonString().getString());
  }

  /**
   * Tests an array property with {@code @Convert}, with and without type information.
   */
  @Test
  void convertedArrayProperty() throws IOException {
    OracleJsonObject untyped = writeOson(osonMapper(), new ConvertedArrayProperty());
    assertEquals("[\"EUR:1\",\"EUR:2\"]", untyped.get("money").toString());

    ObjectMapper mapper = osonMapper();
    mapper.activateDefaultTyping(TYPE_VALIDATOR, ObjectMapper.DefaultTyping.NON_FINAL);
    OracleJsonObject typed = writeOson(mapper, new ConvertedArrayProperty());

    OracleJsonValue stored = typedValue(typed, "money", Money[].class);

    assertEquals("[\"EUR:1\",\"EUR:2\"]", stored.toString());
  }


  /**
   * Tests that a date with a custom format is stored as a formatted string.
   */
  @Test
  void typedDateWithFormat() throws IOException {
    OracleJsonObject oson = writeOson(osonMapper(), new FormattedDates());

    assertEquals("2026/01/15",
        typedValue(oson, "date", LocalDate.class).asJsonString().getString());
    assertEquals("2026/01/15 10:30",
        typedValue(oson, "dateTime", LocalDateTime.class).asJsonString().getString());
  }

  /**
   * Tests that dates written to JSON text, not OSON, use the Jackson format.
   */
  @Test
  void typedDateInJsonText() throws IOException {
    ObjectMapper mapper = configure(new ObjectMapper(new JsonFactory()));
    mapper.activateDefaultTyping(TYPE_VALIDATOR);

    String json = mapper.writeValueAsString(map(LocalDate.of(2026, 1, 15)));

    assertEquals("{\"value\":[\"java.time.LocalDate\",\"2026-01-15\"]}", json);
  }


  /**
   * A mapper with the default OSON configuration.
   */
  private static ObjectMapper osonMapper() {
    return configure(new ObjectMapper(new OsonFactory()));
  }

  /**
   * A mapper with the default OSON configuration and default typing.
   */
  private static ObjectMapper typedMapper() {
    ObjectMapper mapper = osonMapper();
    mapper.activateDefaultTyping(TYPE_VALIDATOR);
    return mapper;
  }

  private static ObjectMapper configure(ObjectMapper mapper) {
    mapper.registerModule(new JavaTimeModule());
    mapper.registerModule(new OsonModule());
    mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    return mapper;
  }

  /**
   * A map with one entry, {@code "value"}, declared as {@code Object}.
   */
  private static Map<String, Object> map(Object value) {
    return Collections.singletonMap("value", value);
  }

  /**
   * Writes a value to OSON and reads it back as an OSON object.
   */
  private static OracleJsonObject writeOson(ObjectMapper mapper, Object value) throws IOException {
    byte[] oson = mapper.writeValueAsBytes(value);
    return JSON_FACTORY.createJsonBinaryValue(ByteBuffer.wrap(oson)).asJsonObject();
  }

  /**
   * Checks that a property is written as {@code ["class name", value]} with
   * the given class, and returns the value.
   */
  private static OracleJsonValue typedValue(OracleJsonObject oson, String name, Class<?> type) {
    OracleJsonValue property = oson.get(name);
    assertTrue(property instanceof OracleJsonArray, name + " has no type information");

    OracleJsonArray typed = property.asJsonArray();
    assertEquals(2, typed.size());
    assertEquals(type.getName(), typed.getString(0));
    return typed.get(1);
  }


  public enum Color { RED, GREEN, BLUE }

  public static class EnumAsString {
    @Enumerated(EnumType.STRING)
    @JsonTypeInfo(use = JsonTypeInfo.Id.CLASS)
    public Color color = Color.GREEN;
  }

  public static class EnumAsOrdinal {
    @Enumerated(EnumType.ORDINAL)
    @JsonTypeInfo(use = JsonTypeInfo.Id.CLASS)
    public Color color = Color.GREEN;
  }

  public static class Money implements Serializable {
    private static final long serialVersionUID = 1L;
    public long cents;

    public Money() {
    }

    Money(long cents) {
      this.cents = cents;
    }
  }

  /**
   * Converts {@link Money} to a string such as {@code "EUR:150"}.
   */
  public static class MoneyConverter implements AttributeConverter<Money, String> {
    @Override
    public String convertToDatabaseColumn(Money money) {
      return "EUR:" + money.cents;
    }

    @Override
    public Money convertToEntityAttribute(String value) {
      return new Money(Long.parseLong(value.substring(4)));
    }
  }

  public static class SerializableProperty {
    @JsonTypeInfo(use = JsonTypeInfo.Id.CLASS)
    public Money money = new Money(150);
  }

  public static class ConvertedProperty {
    @Convert(converter = MoneyConverter.class)
    @JsonTypeInfo(use = JsonTypeInfo.Id.CLASS)
    public Money money = new Money(150);
  }

  public static final class ConvertedArrayProperty {
    @Convert(converter = MoneyConverter.class)
    public Money[] money = {new Money(1), new Money(2)};
  }

  public static class FormattedDates {
    @JsonFormat(pattern = "yyyy/MM/dd")
    @JsonTypeInfo(use = JsonTypeInfo.Id.CLASS)
    public LocalDate date = LocalDate.of(2026, 1, 15);

    @JsonFormat(pattern = "yyyy/MM/dd HH:mm")
    @JsonTypeInfo(use = JsonTypeInfo.Id.CLASS)
    public LocalDateTime dateTime = LocalDateTime.of(2026, 1, 15, 10, 30);
  }
}
