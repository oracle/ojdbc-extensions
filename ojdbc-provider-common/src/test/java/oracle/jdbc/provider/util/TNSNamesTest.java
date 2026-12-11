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

package oracle.jdbc.provider.util;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that {@link TNSNames#read(java.io.InputStream)} parses a well-formed
 * tnsnames.ora and fails with a clear exception, rather than a
 * {@link StringIndexOutOfBoundsException}, when the content is malformed - for
 * example when it was decoded from invalid or incomplete base64.
 */
public class TNSNamesTest {

  private static TNSNames read(String content) {
    return TNSNames.read(new ByteArrayInputStream(content.getBytes(UTF_8)));
  }

  /**
   * A parameter-start line (not blank, indented, or commented) that contains no
   * space has no alias/value separator. Before the fix this reached
   * {@code line.substring(0, -1)} and threw a
   * {@link StringIndexOutOfBoundsException}; it must now throw an
   * {@link IllegalStateException} that names the malformed content.
   */
  @Test
  public void readThrowsClearExceptionForParameterLineWithoutSpace() {
    IllegalStateException thrown = assertThrows(
        IllegalStateException.class,
        () -> read("brokenline_without_space\n"));
    assertTrue(
        thrown.getMessage().contains("Malformed tnsnames.ora"),
        "message should name the malformed content, was: " + thrown.getMessage());
  }

  /**
   * A well-formed ADB-style entry is still parsed, resolvable by both its alias
   * and its consumer group.
   */
  @Test
  public void readParsesWellFormedEntry() {
    TNSNames tnsNames = read(
        "mydb_high = (DESCRIPTION=(ADDRESS=(PROTOCOL=tcps)(HOST=example.com)"
            + "(PORT=1522))(CONNECT_DATA=(SERVICE_NAME=abc_high.adb.oraclecloud.com)))\n");

    String byAlias = tnsNames.getConnectionStringByAlias("mydb_high");
    assertNotNull(byAlias, "entry should be resolvable by its alias");
    assertTrue(byAlias.contains("DESCRIPTION"), "alias value should be the descriptor");

    assertEquals(
        byAlias,
        tnsNames.getConnectionString(TNSNames.ConsumerGroup.HIGH),
        "the _high alias should also resolve as the HIGH consumer group");
  }
}
