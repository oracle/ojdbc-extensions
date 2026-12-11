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

import com.fasterxml.jackson.core.*;
import com.fasterxml.jackson.core.io.IOContext;
import oracle.sql.json.OracleJsonFactory;
import oracle.sql.json.OracleJsonGenerator;
import oracle.sql.json.OracleJsonParser;

import java.io.*;
import java.net.URL;
import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * This class extends the {@link JsonFactory} class to provide custom JSON generation and parsing
 * capabilities for OSON using {@link OsonGenerator} and {@link OsonParser}. This class overrides methods from
 * JsonFactory to create instances of {@link OsonGenerator} and {@link OsonParser}.This class is used the same
 * way as {@link JsonFactory}. It is thread safe.
 *
 * Usage Example:
 * <pre><code>
 *    JsonFactory osonFactory = new OsonFactory();
 *    ObjectMapper objectMapper = new ObjectMapper(osonFactory);
 *    objectMapper.findAndRegisterModules();
 *    // to add OSON serialization/deserialization capabilities.
 *    objectMapper.registerModule(new OsonModule());
 *    // use osonFactory to create Generators/Parsers and the
 *    // mapper to serialize/deserialize.
 * </code></pre>
 */

public class OsonFactory extends JsonFactory {
  private final Logger logger = Logger.getLogger(OsonFactory.class.getName());
  /**
   * {@link OracleJsonFactory} object to create generator/parser instances.
   */
  private final OracleJsonFactory factory;

  /**
   * Creates an OSON factory with a new Oracle JSON factory.
   */
  public OsonFactory() {
    this(new OracleJsonFactory());
  }

  /**
   * Creates an OSON factory using the supplied Oracle JSON factory.
   *
   * @param factory Oracle JSON factory used to create OSON generators and parsers
   * @throws NullPointerException if {@code factory} is {@code null}
   */
  public OsonFactory(OracleJsonFactory factory) {
    this.factory = Objects.requireNonNull(factory, "factory");
  }

  /**
   * Returns the Oracle JSON factory used by this OSON factory.
   *
   * @return the Oracle JSON factory used to create OSON generators and parsers
   */
  public OracleJsonFactory getOracleJsonFactory() {
    return factory;
  }

  /**
   * Creates a JSON generator that writes to the given output stream, using UTF-8 encoding.
   *
   * @param out The output stream to write JSON content to.
   * @return A custom OsonGenerator instance.
   * @throws IOException If an I/O error occurs.
   */
  @Override
  public JsonGenerator createGenerator(OutputStream out) throws IOException {
    logger.log(Level.FINEST, "createGenerator(OutputStream)");
    return createGenerator(out, JsonEncoding.UTF8);
  }

  /**
   * Creates a JSON generator that writes to the given output stream with the specified encoding.
   *
   * @param out The output stream to write JSON content to.
   * @param enc The encoding to use for the generator.
   * @return A custom OsonGenerator instance.
   * @throws IOException If an I/O error occurs.
   */
  @Override
  public JsonGenerator createGenerator(OutputStream out, JsonEncoding enc) throws IOException {
    logger.log(Level.FINEST, "createGenerator(OutputStream, JsonEncoding)");
    IOContext ctxt = _createContext(_createContentReference(out), true);
    ctxt.setEncoding(enc);
    if (_outputDecorator != null) {
      out = _outputDecorator.decorate(ctxt, out);
    }

    OsonGenerator g = new OsonGenerator(_generatorFeatures, null,
        factory.createJsonBinaryGenerator(out), out, ctxt);
    ObjectCodec codec = getCodec();
    if (codec != null) {
      g.setCodec(codec);
    }
    if (_characterEscapes != null) {
      g.setCharacterEscapes(_characterEscapes);
    }
    return g;
  }

  /**
   * Creates a JSON generator that writes to the given writer.
   *
   * @param out The writer to write JSON content to.
   * @return A custom OsonGenerator instance.
   * @throws IOException If an I/O error occurs.
   */
  @Override
  public JsonGenerator createGenerator(Writer out) throws IOException {
    logger.log(Level.FINEST, "createGenerator(Writer)");
    IOContext ctxt = _createContext(_createContentReference(out), true);
    OsonGenerator g = new OsonGenerator(_generatorFeatures, null,
        factory.createJsonTextGenerator(_decorate(out,ctxt)), ctxt);
    ObjectCodec codec = getCodec();
    if (codec != null) {
      g.setCodec(codec);
    }
    if (_characterEscapes != null) {
      g.setCharacterEscapes(_characterEscapes);
    }
    return g;
  }

  /**
   * Creates a JSON generator that writes to the given DataOutput stream.
   *
   * @param out The DataOutput stream to write JSON content to.
   * @return A custom OsonGenerator instance.
   * @throws IOException If an I/O error occurs.
   */
  @Override
  public JsonGenerator createGenerator(DataOutput out) throws IOException {
    logger.log(Level.FINEST, "createGenerator(DataOutput)");
    return createGenerator((OutputStream) out, JsonEncoding.UTF8);
  }

  /**
   * Creates a JSON generator that writes to the given DataOutput stream and Encoding.
   *
   * @param out The DataOutput stream to write JSON content to.
   * @return A custom OsonGenerator instance.
   * @throws IOException If an I/O error occurs.
   */
  @Override
  public JsonGenerator createGenerator(DataOutput out, JsonEncoding enc) throws IOException {
    logger.log(Level.FINEST, "createGenerator(DataOutput, JsonEncoding)");
    return createGenerator((OutputStream) out, enc);
  }

  /**
   * Creates a JSON generator that writes to the specified file with the given encoding.
   *
   * @param f The file to write JSON content to.
   * @param enc The encoding to use.
   * @return A custom OsonGenerator instance.
   * @throws IOException If an I/O error occurs.
   */
  @Override
  public JsonGenerator createGenerator(File f, JsonEncoding enc) throws IOException {
    logger.log(Level.FINEST, "createGenerator(File, JsonEncoding)");
    OutputStream out = new FileOutputStream(f);
    IOContext ctxt = _createContext(_createContentReference(out), true);
    ctxt.setEncoding(enc);
    if (enc == JsonEncoding.UTF8 && _outputDecorator != null) {
      out = _outputDecorator.decorate(ctxt, out);
    }
    return createGenerator(out, enc);
  }

  /**
   * Creates a JSON generator using the provided OracleJsonGenerator instance.
   *
   * @param oGen The OracleJsonGenerator to use for generating JSON content.
   * @return A custom OsonGenerator instance.
   */
  public JsonGenerator createGenerator(OracleJsonGenerator oGen) {
    logger.log(Level.FINEST, "createGenerator(OracleJsonGenerator)");
    OsonGenerator g = new OsonGenerator(_generatorFeatures, (ObjectCodec) null, oGen, (IOContext) null);
    ObjectCodec codec = getCodec();
    if (codec != null) {
      g.setCodec(codec);
    }
    if (_characterEscapes != null) {
      g.setCharacterEscapes(_characterEscapes);
    }
    return g;
  }

  /**
   * Creates a JSON parser from a byte array.
   *
   * @param data The byte array containing JSON content.
   * @return A custom OsonParser instance.
   */
  @Override
  public JsonParser createParser(byte[] data) {
    logger.log(Level.FINEST, "createParser(byte[])");
    IOContext ctxt = _createContext(_createContentReference(data), true);
    return _createParser(data, 0, data.length, ctxt);
  }

  /**
   * Creates a JSON parser from a char array.
   *
   * @param content The char array containing JSON content.
   * @return A custom OsonParser instance.
   */
  @Override
  public JsonParser createParser(char[] content) {
    logger.log(Level.FINEST, "createParser(char[])");
    IOContext ctxt = _createContext(_createContentReference(content), true);
    return _createParser(content, 0, content.length, ctxt, false);
  }

  /**
   * Creates a JSON parser from a File.
   *
   * @param f The file containing JSON content.
   * @return A custom OsonParser instance.
   */
  @SuppressWarnings({ "resource" })
  @Override
  public JsonParser createParser(File f) throws IOException {
    logger.log(Level.FINEST, "createParser(File)");
    IOContext ctxt = _createContext(_createContentReference(f), true);
    InputStream in = new FileInputStream(f);
    if (_inputDecorator != null) {
      in = _inputDecorator.decorate(ctxt, in);
    }
    return _createParser(in, ctxt);
  }

  /**
   * Creates a JSON parser from a Reader.
   *
   * @param r The reader containing JSON content.
   * @return A custom OsonParser instance.
   */
  @Override
  public JsonParser createParser(Reader r) throws IOException {
    logger.log(Level.FINEST, "createParser(Reader)");
    IOContext ctxt = _createContext(_createContentReference(r), true);
    return _createParser(_decorate(r,ctxt), ctxt);
  }

  /**
   * Creates a JSON parser from a Input Stream.
   *
   * @param in The inputStream containing JSON content.
   * @return A custom OsonParser instance.
   */
  @Override
  public JsonParser createParser(InputStream in) throws IOException {
    logger.log(Level.FINEST, "createParser(InputStream)");
    IOContext ctxt = _createContext(_createContentReference(in), true);
    return _createParser(_decorate(in, ctxt), ctxt);
  }

  /**
   * Creates a JSON parser from a Json String.
   *
   * @param content The String containing JSON content.
   * @return A custom OsonParser instance.
   */
  @Override
  public JsonParser createParser(String content) throws IOException {
    logger.log(Level.FINEST, "createParser(String)");
    IOContext ctxt = _createContext(_createContentReference(content), true);
    return _createParser(content.toCharArray(), 0, content.length(), ctxt, false);
  }

  /**
   * Method for constructing JSON parser instance to parse contents of resource reference by given URL.
   *
   * @param url URL pointing to resource that contains JSON content to parse
   *
   * @return
   * @throws IOException
   */
  @Override
  public JsonParser createParser(URL url) throws IOException {
    logger.log(Level.FINEST, "createParser(URL)");
    IOContext ctxt = _createContext(_createContentReference(url), true);
    InputStream in = _optimizedStreamFromURL(url);
    if (_inputDecorator != null) {
      in = _inputDecorator.decorate(ctxt, in);
    }
    return _createParser(in, ctxt);
  }

  /**
   * Creates a JSON parser from a byte[]
   *
   * @param data Buffer that contains data to parse
   * @param offset Offset of the first data byte within buffer
   * @param len Length of contents to parse within buffer
   *
   * @return
   * @throws IOException
   */
  @Override
  public JsonParser createParser(byte[] data, int offset, int len) throws IOException {
    logger.log(Level.FINEST, "createParser(byte[], int, int)");
    IOContext ctxt = _createContext(_createContentReference(data, offset, len), true);
    if (_inputDecorator != null) {
      InputStream in = _inputDecorator.decorate(ctxt, data, offset, len);
      if (in != null) {
        return _createParser(in, ctxt);
      }
    }
    return _createParser(data, offset, len, ctxt);
  }

  /**
   * Creates a JSON parser from a char[].
   *
   * @param content char[] containing the JSON data
   * @param offset offset of the first json data in char[]
   * @param len length of the data
   * @return
   * @throws IOException
   */
  @Override
  public JsonParser createParser(char[] content, int offset, int len) throws IOException {
    logger.log(Level.FINEST, "createParser(char[], int, int)");
    IOContext ctxt = _createContext(_createContentReference(content, offset, len), true);
    Reader r = new CharArrayReader(content, offset, len);
    if (_inputDecorator != null) {
      r = _inputDecorator.decorate(ctxt, r);
    }
    return _createParser(r, ctxt);
  }

  /**
   * Creates a OSON parser from a InputStream
   *
   * @param in InputStream to use for reading content to parse
   * @param ctxt I/O context to use for parsing
   *
   * @return
   */
  @Override
  public JsonParser _createParser(InputStream in, IOContext ctxt) {
    logger.log(Level.FINEST, "_createParser(InputStream)");
    return new OsonParser(ctxt, _factoryFeatures, factory.createJsonBinaryParser(in));
  }

  /**
   *  Creates a OSON parser from a Reader
   * @param r Reader to use for reading content to parse
   * @param ctxt I/O context to use for parsing
   *
   * @return
   */
  @Override
  public JsonParser _createParser(Reader r, IOContext ctxt) {
    logger.log(Level.FINEST, "_createParser(Reader)");
    return new OsonParser(ctxt, _factoryFeatures, factory.createJsonTextParser(r));
  }

  /**
   *  Creates a OSON parser from a char[].
   *
   * @param data Buffer that contains content to parse
   * @param offset Offset to the first character of data to parse
   * @param len Number of characters within buffer to parse
   * @param ctxt I/O context to use for parsing
   * @param recyclable Whether input buffer is recycled by the factory
   *
   * @return
   */
  @Override
  public JsonParser _createParser(char[] data, int offset, int len, IOContext ctxt, boolean recyclable) {
    logger.log(Level.FINEST, "_createParser(char[], int, int, IOContext)");
    return new OsonParser(ctxt, _factoryFeatures,
        factory.createJsonTextParser(new CharArrayReader(data, offset, len)));
  }

  /**
   *  Creates a JSON parser from a byte[]
   * @param data Buffer that contains content to parse
   * @param offset Offset to the first character of data to parse
   * @param len Number of characters within buffer to parse
   * @param ctxt I/O context to use for parsing
   *
   * @return
   */
  @Override
  public JsonParser _createParser(byte[] data, int offset, int len, IOContext ctxt) {
    logger.log(Level.FINEST, "_createParser(byte[], int, int, IOContext)");
    return new OsonParser(ctxt, _factoryFeatures,
        factory.createJsonBinaryParser(ByteBuffer.wrap(data, offset, len)));
  }

  /**
   * Creates a JSON parser from a OracleJsonParser.
   * @param oParser
   * @return
   */
  public JsonParser createParser(OracleJsonParser oParser) {
    logger.log(Level.FINEST, "createParser(OracleJsonParser)");
    return new OsonParser(this._createContext(null, false), _factoryFeatures, oParser);
  }

  /**
   * Creates a OSON parser from DataInput.
   *
   * Please note that creating OSON parser is not supported natively
   * for DataInput. The DataInput in converted to InputStream and then
   * parser is created using InputStream.
   * The data is read one-byte at a time by the InputStream wrapper. So
   * creating the parser with DataInput using this API may not be efficient.
   *
   * @param input DataInput to use for reading content to parse
   * @param ctxt I/O context to use for parsing
   *
   * @return the JsonParser from DataInput
   */
  @Override
  protected JsonParser _createParser(DataInput input, IOContext ctxt) {
    logger.log(Level.FINEST, "_createParser(DataInput, IOContext)");
    InputStream stream = new InputStream() {
      @Override
      public int read() throws IOException {
        try {
          return input.readUnsignedByte();
        }catch (EOFException e) {
          return -1;
        }
      }
    };
    return new OsonParser(ctxt, _factoryFeatures,
            factory.createJsonBinaryParser(stream));

  }
}
