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

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Convert;
import oracle.jdbc.provider.oson.OsonFactory;
import oracle.jdbc.provider.oson.OsonModule;
import oracle.sql.json.OracleJsonFactory;
import oracle.sql.json.OracleJsonGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that properties read by an OSON deserializer assigned to the property
 * are read back when they are written with type information.
 *
 * <p>These deserializers are used for properties with {@code @Convert} and for
 * properties of a custom {@link Serializable} type. Each test writes a value
 * with type information and reads it back.</p>
 */
class TypedDeserializationTest {

  /**
   * Tests a property of a custom {@link Serializable} type.
   */
  @ParameterizedTest(name = "{0}")
  @EnumSource(value = JsonTypeInfo.As.class, names = {"WRAPPER_ARRAY", "PROPERTY", "WRAPPER_OBJECT", "EXISTING_PROPERTY"})
  void serializablePropertyIsReadBack(JsonTypeInfo.As inclusion) throws IOException {
    ObjectMapper mapper = typedMapper(inclusion);

    SerializableProperty read = readBack(mapper, new SerializableProperty());

    assertEquals(new Money(150), read.money);
  }

  /**
   * Tests a property with {@code @Convert}.
   */
  @ParameterizedTest(name = "{0}")
  @EnumSource(value = JsonTypeInfo.As.class, names = {"WRAPPER_ARRAY", "PROPERTY", "WRAPPER_OBJECT", "EXISTING_PROPERTY"})
  void convertedPropertyIsReadBack(JsonTypeInfo.As inclusion) throws IOException {
    ObjectMapper mapper = typedMapper(inclusion);

    ConvertedProperty read = readBack(mapper, new ConvertedProperty());

    assertEquals(new Money(150), read.money);
  }

  /**
   * Tests an array property with {@code @Convert}.
   */
  @ParameterizedTest(name = "{0}")
  @EnumSource(value = JsonTypeInfo.As.class, names = {"WRAPPER_ARRAY", "PROPERTY", "WRAPPER_OBJECT", "EXISTING_PROPERTY"})
  void convertedArrayPropertyIsReadBack(JsonTypeInfo.As inclusion) throws IOException {
    ObjectMapper mapper = typedMapper(inclusion);

    ConvertedArrayProperty read = readBack(mapper, new ConvertedArrayProperty());

    assertArrayEquals(new Money[] {new Money(1), new Money(2)}, read.money);
  }

  /**
   * Tests type information written in another property of the object.
   * This form is only available with {@code @JsonTypeInfo}.
   */
  @Test
  void externalTypeInformationIsReadBack() throws IOException {
    ObjectMapper mapper = osonMapper();

    assertEquals(new Money(150), readBack(mapper, new ExternalSerializableProperty()).money);
    assertEquals(new Money(150), readBack(mapper, new ExternalConvertedProperty()).money);
  }

  // ------------------------------------------------------------------ errors

  /**
   * Tests that a value followed by more content in the type information is rejected.
   */
  @Test
  void missingEndOfTypeInformationIsReported() throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (OracleJsonGenerator generator = new OracleJsonFactory().createJsonBinaryGenerator(out)) {
      generator.writeStartObject();
      generator.writeKey("money");
      generator.writeStartArray();
      generator.write(Money.class.getName());
      generator.write("EUR:150");
      generator.write("unexpected");
      generator.writeEnd();
      generator.writeEnd();
    }

    ObjectMapper mapper = typedMapper(JsonTypeInfo.As.WRAPPER_ARRAY);

    MismatchedInputException error = assertThrows(MismatchedInputException.class,
        () -> mapper.readValue(out.toByteArray(), ConvertedProperty.class));
    assertTrue(error.getMessage().contains("Expected the end of the type information"));
  }

  /**
   * Tests that an array written without type information is rejected, not read as empty.
   */
  @Test
  void arrayWithoutTypeInformationIsReported() throws IOException {
    byte[] oson = osonMapper().writeValueAsBytes(new ConvertedArrayProperty());

    ObjectMapper mapper = typedMapper(JsonTypeInfo.As.WRAPPER_ARRAY);

    MismatchedInputException error = assertThrows(MismatchedInputException.class,
        () -> mapper.readValue(oson, ConvertedArrayProperty.class));
    assertTrue(error.getMessage().contains("Expected an array after the type information"));
  }


  /**
   * A mapper with the default OSON configuration.
   */
  private static ObjectMapper osonMapper() {
    ObjectMapper mapper = new ObjectMapper(new OsonFactory());
    mapper.registerModule(new JavaTimeModule());
    mapper.registerModule(new OsonModule());
    mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    return mapper;
  }

  /**
   * A mapper that writes type information for values of a class that is not
   * final, such as {@link Money}, in the given form.
   */
  private static ObjectMapper typedMapper(JsonTypeInfo.As inclusion) {
    ObjectMapper mapper = osonMapper();
    mapper.activateDefaultTyping(
        BasicPolymorphicTypeValidator.builder()
            .allowIfSubType(Money.class)
            .allowIfSubType(Money[].class)
            .build(),
        ObjectMapper.DefaultTyping.NON_FINAL,
        inclusion);
    return mapper;
  }

  /**
   * Writes a value to OSON and reads it back.
   */
  @SuppressWarnings("unchecked")
  private static <T> T readBack(ObjectMapper mapper, T value) throws IOException {
    byte[] oson = mapper.writeValueAsBytes(value);
    return (T) mapper.readValue(oson, value.getClass());
  }


  public static class Money implements Serializable {
    private static final long serialVersionUID = 1L;
    public long cents;

    public Money() {
    }

    Money(long cents) {
      this.cents = cents;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof Money && ((Money) other).cents == cents;
    }

    @Override
    public int hashCode() {
      return Long.hashCode(cents);
    }

    @Override
    public String toString() {
      return "Money(" + cents + ")";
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

  // The classes holding the properties are final, so that only the property
  // gets type information, not the object itself.

  /**
   * Holds a property of a custom {@link Serializable} type.
   * The property is read by {@code OsonSerializableDeserializer}.
   */
  public static final class SerializableProperty {
    public Money money = new Money(150);
  }

  /**
   * Holds a property with {@code @Convert}. The value is stored as the
   * result of the converter. The property is read by
   * {@code OsonConverterDeserializer}.
   */
  public static final class ConvertedProperty {
    @Convert(converter = MoneyConverter.class)
    public Money money = new Money(150);
  }

  /**
   * Holds an array property with {@code @Convert}. Each element is stored as
   * the result of the converter. The property is read by
   * {@code OsonConverterArrayDeserializer}.
   */
  public static final class ConvertedArrayProperty {
    @Convert(converter = MoneyConverter.class)
    public Money[] money = {new Money(1), new Money(2)};
  }

  /**
   * Holds a property of a custom {@link Serializable} type whose class name
   * is written in another property of the object, named {@code moneyType}.
   * The property is read by {@code OsonSerializableDeserializer}.
   */
  public static final class ExternalSerializableProperty {
    @JsonTypeInfo(use = JsonTypeInfo.Id.CLASS, include = JsonTypeInfo.As.EXTERNAL_PROPERTY, property = "moneyType")
    public Money money = new Money(150);
  }

  /**
   * Holds a property with {@code @Convert} whose class name is written in
   * another property of the object, named {@code moneyType}. The property is
   * read by {@code OsonConverterDeserializer}.
   */
  public static final class ExternalConvertedProperty {
    @Convert(converter = MoneyConverter.class)
    @JsonTypeInfo(use = JsonTypeInfo.Id.CLASS,
        include = JsonTypeInfo.As.EXTERNAL_PROPERTY, property = "moneyType")
    public Money money = new Money(150);
  }
}
