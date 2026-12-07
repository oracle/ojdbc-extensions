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

package oracle.jdbc.provider.oson;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import oracle.jdbc.spi.OsonConverter;
import oracle.sql.json.OracleJsonGenerator;
import oracle.sql.json.OracleJsonParser;

import java.io.IOException;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Converter class that facilitates the integration of Jackson and Oson libraries.
 * This class implements the {@link OsonConverter} interface and uses Jackson's {@link ObjectMapper}
 * for serializing and deserializing objects in the Oson format.
 * <p>
 * The class provides methods to serialize objects into Oson format and deserialize Oson format
 * data into Java objects. It uses {@link OsonFactory} to create Oson-compatible generators and parsers.
 * </p>
 *
 * Usage Example:
 * <pre>
 * <code>
 *     Employee employee = getEmployee(); // sample POJO
 *     JacksonOsonConverter conv = new JacksonOsonConverter();
 *     OracleJsonFactory jsonFactory = new OracleJsonFactory();
 *     try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
 *       try (OracleJsonGenerator generator = jsonFactory.createJsonBinaryGenerator(out)) {
 *           conv.serialize(generator, employee);
 *        }
 *        try (ByteArrayInputStream in = new ByteArrayInputStream(out.toByteArray())) {
 *            try (OracleJsonParser oParser = jsonFactory.createJsonBinaryParser(in)) {
 *               Employee deserEmp = (Employee) conv.deserialize(oParser, Employee.class);
 *             }
 *         }
 *       }
 * </code>
 * </pre>
 * @see OsonConverter
 * @see ObjectMapper
 * @see OsonFactory
 * @see OracleJsonGenerator
 * @see OracleJsonParser
 * @see JavaType
 */
public class JacksonOsonConverter implements OsonConverter{

  private final OsonFactory osonFactory;
  private final ObjectMapper om;
  private static final Logger logger = Logger.getLogger(JacksonOsonConverter.class.getName());

  /**
   * Creates a converter with its own OSON factory and object mapper.
   */
  public JacksonOsonConverter() {
    this(new OsonFactory());
  }

  /**
   * Creates a converter that uses the given OSON factory and an object mapper
   * with the default OSON configuration.
   *
   * @param osonFactory OSON factory used by this converter
   * @throws NullPointerException if the factory is {@code null}
   */
  public JacksonOsonConverter(OsonFactory osonFactory) {
    this(osonFactory, createConfiguredMapper(
        Objects.requireNonNull(osonFactory, "osonFactory must not be null")));
  }

  /**
   * Creates a converter that uses the given OSON factory and object mapper.
   *
   * <p>Use this constructor when you need a specific or custom object mapper
   * to serialize and deserialize values. To keep the default configuration
   * and add to it, start from {@link #createDefaultObjectMapper(OsonFactory)}.</p>
   *
   * <p>The converter keeps a reference to the given mapper. Configure the
   * mapper before passing it to this constructor.</p>
   *
   * @param osonFactory OSON factory used by this converter
   * @param objectMapper object mapper used to serialize and deserialize values
   * @throws NullPointerException if the factory or the mapper is {@code null}
   */
  public JacksonOsonConverter(OsonFactory osonFactory, ObjectMapper objectMapper) {
    this.osonFactory = Objects.requireNonNull(osonFactory, "osonFactory must not be null");
    this.om = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
  }

  /**
   * Creates a new object mapper with the default OSON configuration.
   *
   * <p>The returned mapper has the same configuration that a converter
   * created without a custom mapper uses. Customize it as needed, then pass it to
   * {@link #JacksonOsonConverter(OsonFactory, ObjectMapper)}.</p>
   *
   * @param osonFactory OSON factory used by the mapper
   * @return a new object mapper with the default OSON configuration
   * @throws NullPointerException if the factory is {@code null}
   */
  public static ObjectMapper createDefaultObjectMapper(OsonFactory osonFactory) {
    return createConfiguredMapper(
        Objects.requireNonNull(osonFactory, "osonFactory must not be null"));
  }

  /**
   * Creates a new object mapper configured for OSON.
   *
   * <p>The returned mapper is separate from the converter's internal mapper.
   * Changing it does not affect this converter or another mapper.</p>
   *
   * @return a newly configured object mapper
   */
  public ObjectMapper createObjectMapper() {
    return createConfiguredMapper(osonFactory);
  }

  /**
   * Creates and configures an object mapper for OSON.
   *
   * @param factory factory used by the mapper
   * @return configured object mapper
   */
  private static ObjectMapper createConfiguredMapper(OsonFactory factory) {
    ObjectMapper mapper = new ObjectMapper(factory);
    mapper.registerModule(new JavaTimeModule());
    mapper.registerModule(new OsonModule());
    mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    return mapper;
  }

  /**
   * Serializes an object into Oson format using the provided {@link OracleJsonGenerator}.
   *
   * @param oGen the {@link OracleJsonGenerator} for writing Oson output
   * @param object the object to serialize
   * @throws IllegalStateException if serialization fails
   */
  @Override
  public void serialize(OracleJsonGenerator oGen, Object object) throws IllegalStateException {
    logger.log(Level.FINEST, "Serializing to OSON");
    try {
      om.writeValue(osonFactory.createGenerator(oGen), object);
    } 
    catch (IOException e) {
      throw new IllegalStateException("Oson conversion failed", e);
    }
  }

  /**
   * Deserializes an object from Oson format using the provided {@link OracleJsonParser}.
   *
   * @param oParser the {@link OracleJsonParser} for reading Oson input
   * @param type the type of the object to deserialize
   * @return the deserialized object
   * @throws IllegalStateException if deserialization fails
   */
  @Override
  public Object deserialize(OracleJsonParser oParser, Class<?> type) throws IllegalStateException {
    logger.log(Level.FINEST, "Deserializing OSON");
    if(!oParser.hasNext()) return null;
    try {
      return om.readValue(osonFactory.createParser(oParser), type);
    } 
    catch (IOException e) {
      throw new IllegalArgumentException("Object parsing from oson failed", e);
    }
  }

  /**
   * Converts a value from one type to another using Jackson's {@link ObjectMapper}.
   *
   * @param fromValue the value to convert
   * @param javaType the target type
   * @return the converted value
   * @deprecated Create a converter, call {@link #createObjectMapper()}, and
   * call {@link ObjectMapper#convertValue(Object, JavaType)} on the returned mapper.
   */
  @Deprecated
  public static Object convertValue(Object fromValue, JavaType javaType) {
    logger.log(Level.FINEST, "Converting value to JavaType");
    return createConfiguredMapper(new OsonFactory()).convertValue(fromValue, javaType);
  }

  /**
   * Returns a new OSON-configured object mapper.
   * Each call returns an independent mapper that is not shared with another caller.
   *
   * @return a new object mapper with the registered custom modules
   * @deprecated Create a converter and use its {@link #createObjectMapper()} method.
   */
  @Deprecated
  public static ObjectMapper getObjectMapper() {
    return createConfiguredMapper(new OsonFactory());
  }

  /**
   * Returns a new OSON factory.
   * Each call returns an independent factory that is not shared with another caller.
   *
   * @return a new OSON factory
   * @deprecated Create a {@link JacksonOsonConverter} with an explicitly
   * supplied {@link OsonFactory} when a specific factory is needed.
   */
  @Deprecated
  public static OsonFactory getOsonFactory() {
    return new OsonFactory();
  }
}
