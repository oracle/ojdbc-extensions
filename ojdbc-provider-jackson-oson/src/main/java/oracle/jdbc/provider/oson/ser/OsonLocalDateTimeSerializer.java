/*
 ** Copyright (c) 2024 Oracle and/or its affiliates.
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

package oracle.jdbc.provider.oson.ser;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.jsontype.TypeSerializer;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.core.type.WritableTypeId;
import oracle.jdbc.provider.oson.OsonGenerator;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Serializer class for handling {@link LocalDateTime} objects using {@link OsonGenerator}.
 * This class extends {@link StdSerializer} to enable the serialization of {@link LocalDateTime} values into JSON format.
 * <p>
 * It overrides the {@link #serialize(LocalDateTime, JsonGenerator, SerializerProvider)} method to provide
 * a custom implementation that uses the Oson library's {@link OsonGenerator#writeLocalDateTime(LocalDateTime)} method
 * for writing {@link LocalDateTime} values to the JSON output.
 * </p>
 *
 * @see StdSerializer
 * @see OsonGenerator
 * @see LocalDateTime
 */
public class OsonLocalDateTimeSerializer extends LocalDateTimeSerializer {

  /**
   * A singleton instance of the serializer.
   */
  public static final OsonLocalDateTimeSerializer INSTANCE = new OsonLocalDateTimeSerializer();

  /**
   * Default constructor that initializes the serializer for the {@link LocalDateTime} class.
   */
  public OsonLocalDateTimeSerializer() {
    super(null);
  }

  public OsonLocalDateTimeSerializer(DateTimeFormatter f) {
    super(f);
  }

  protected OsonLocalDateTimeSerializer(LocalDateTimeSerializer base, Boolean useTimestamp, Boolean useNanoseconds, DateTimeFormatter f) {
    super(base, useTimestamp, useNanoseconds, f);
  }

  @Override
  protected LocalDateTimeSerializer withFormat(Boolean useTimestamp, DateTimeFormatter f, JsonFormat.Shape shape) {
    return new OsonLocalDateTimeSerializer(this, useTimestamp, _useNanoseconds, f);
  }

  @Override
  protected DateTimeFormatter _defaultFormatter() {
    return super._defaultFormatter();
  }

  /**
   * Serializes a {@link LocalDateTime} object into JSON format using the {@link OsonGenerator}.
   *
   * @param value the {@link LocalDateTime} value to serialize
   * @param gen the {@link JsonGenerator} for writing JSON output
   * @param provider the serializer provider
   * @throws IOException if there is a problem with writing the output
   */
  @Override
  public void serialize(LocalDateTime value, JsonGenerator gen, SerializerProvider provider) throws IOException {
    if (_formatter != null || (_shape != null && _shape != JsonFormat.Shape.ANY)) {
      super.serialize(value, gen, provider);
      return;
    }

    if (gen instanceof OsonGenerator) {
      ((OsonGenerator) gen).writeLocalDateTime(value);
    }
    else {
      super.serialize(value, gen, provider);
    }
  }

  /**
   * Serializes a {@link LocalDateTime} together with its type information.
   *
   * <p>Jackson calls this method instead of {@link #serialize} when type
   * information must be written with the value, for example when default typing
   * is enabled on the {@code ObjectMapper} or {@code @JsonTypeInfo} is used.</p>
   *
   * <p>When the value is written to OSON without a custom format, the type
   * information is written around the value, and the value itself is written by
   * {@link #serialize} as a native OSON timestamp, the same as without type
   * information. Otherwise, the default Jackson behavior is used.</p>
   *
   * @param value the value to serialize
   * @param gen the generator used to write the value
   * @param provider the serializer provider
   * @param typeSer the serializer that writes the type information
   * @throws IOException if the value cannot be written
   */
  @Override
  public void serializeWithType(LocalDateTime value, JsonGenerator gen, SerializerProvider provider,
                                TypeSerializer typeSer) throws IOException {
    if (!writesNativeOson(gen)) {
      super.serializeWithType(value, gen, provider, typeSer);
      return;
    }
    WritableTypeId typeId = typeSer.writeTypePrefix(gen,
        typeSer.typeId(value, JsonToken.VALUE_EMBEDDED_OBJECT));
    serialize(value, gen, provider);
    typeSer.writeTypeSuffix(gen, typeId);
  }

  /**
   * Returns {@code true} if {@link #serialize} writes the value as a native
   * OSON value: the generator is an {@link OsonGenerator} and no custom format
   * or shape is configured.
   *
   * @param gen the generator used to write the value
   * @return {@code true} if the value is written as a native OSON value
   */
  private boolean writesNativeOson(JsonGenerator gen) {
    return gen instanceof OsonGenerator
        && _formatter == null
        && (_shape == null || _shape == JsonFormat.Shape.ANY);
  }

  @Override
  protected JsonToken serializationShape(SerializerProvider provider) {
    return super.serializationShape(provider);
  }

  @Override
  protected LocalDateTimeSerializer withFeatures(Boolean writeZoneId, Boolean writeNanoseconds) {
    return (LocalDateTimeSerializer) super.withFeatures(writeZoneId, writeNanoseconds);
  }
}
