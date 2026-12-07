# OSON Provider for Jackson
## Overview
The **OSON Provider for Jackson** is a module that provides support for serializing and deserializing Oracle JSON (OSON) data using Jackson APIs. 
It includes custom generators, parsers, serializers, and deserializers for POJO mapping and Java types, ensuring efficient 
JSON data handling in Oracle environments.
The module implements [**oracle.jdbc.spi.JsonProvider**](https://docs.oracle.com/en/database/oracle/oracle-database/23/jajdb/oracle/jdbc/spi/OsonProvider.html) 
in order to use the Oracle JDBC driver's JSON processing capabilities. It, therefore, requires the **23.6** JDBC Thin Driver (or higher).  
## Features
- **OSON Generators**: Custom logic for generating Oracle JSON (OSON) representations of Java objects.
- **OSON Parsers**: Parsing Oracle-specific JSON(OSON bytes) data into Java objects.
- **Serializers**: Custom serializers for transforming Java types into OSON bytes.
- **Deserializers**: Custom deserializers for mapping OSON bytes back into Java POJOs.
- **POJO Mapping**: Seamless mapping between Plain Old Java Objects (POJOs) and Oracle OSON formats.
- **Java Types Handling**: Support for various complex and basic Java types during serialization and deserialization.
- **Jackson Annotation support**: Support for Jackson Annotations. Note: When **@Format** annotation is used, the values are processed as Strings.

## Java type to OSON Mappings
When the **OSON Provider for Jackson** is used the Java types are stored as their corresponding OSON types. The type
mapping is given by the following table.

| **Java Type**                              | **OSON Type**      |
|--------------------------------------------|--------------------|
| `LocalDateTime`                            | `OSON TIMESTAMP`   |
| `OffsetDateTime`                           | `OSON TIMESTAMPTZ` |
| `Period`                                   | `OSON INTERVALYM`  |
| `Duration`                                 | `OSON INTERVALDS`  |
| `BigInteger`                               | `OSON NUMBER`      |
| `Year`                                     | `OSON NUMBER`      |
| `byte[]`                                   | `OSON byte[]`      |
| `java.util.Date`                           | `OSON TIMESTAMP`   |
| `java.sql.Date`                            | `OSON DATE`        |
| `Timestamp`                                | `OSON TIMESTAMP`   |
| `LocalDate`                                | `OSON DATE`        |
| `Boolean`                                  | `OSON BOOLEAN`     |
| `UUID`                                     | `OSON UUID byte[]` |


## Installation

All providers in this module are distributed as single jar on the Maven Central
Repository. The jar is compiled for JDK 8, and is forward compatible with later
JDK versions. The coordinates for the latest release are:
```xml
<dependency>
  <groupId>com.oracle.database.jdbc</groupId>
  <artifactId>ojdbc-provider-jackson-oson</artifactId>
  <version>1.1.1</version>
</dependency>
```
### Note
This module does not include the Oracle JDBC driver. Your application must
declare its own driver (`ojdbc8`, `ojdbc11`, `ojdbc17`), and no exclusion
of `ojdbc8` is needed. See
[Oracle JDBC Driver Dependency](../README.md#oracle-jdbc-driver-dependency)
for details, including how to find the driver version used by each release.

## Running This Jar Directly

Running the jar directly gives you a friendly introduction:

```bash
java -jar ojdbc-provider-jackson-oson-1.1.1.jar
```

It prints the module's name and version, a short description, and a
link to the docs. 

For direct `java -jar` execution, `ojdbc-provider-common-1.1.1.jar` must
be present in the same directory as this jar.

## Building the provider module
1. Clone the repository:
   ```bash
   git clone https://github.com/oracle/ojdbc-extensions.git
2. Navigate to the project directory:
   ```bash
   cd ojdbc-provider-jackson-oson
3. Build the module and it's dependencies:
   ```bash
   mvn clean -pl ojdbc-provider-jackson-oson -amd install

## Usage
Usage Examples for Oracle Jackson OSON Provider Extensions can be found at [ojdbc-provider-samples](../ojdbc-provider-samples/src/main/java/oracle/jdbc/provider/oson/sample)

## Using a custom ObjectMapper
By default, the provider uses its own `ObjectMapper`. To use a mapper with your own
configuration, create it with `JacksonOsonConverter.createDefaultObjectMapper`, customize it,
and pass it to the `JacksonOsonConverter` constructor:

```java
OsonFactory factory = new OsonFactory();
ObjectMapper mapper = JacksonOsonConverter.createDefaultObjectMapper(factory);
// add your own configuration to the mapper
JacksonOsonConverter converter = new JacksonOsonConverter(factory, mapper);
```

## Samples Explanation
- **[AccessJsonColumnUsingPOJOAndJsonProvider](../ojdbc-provider-samples/src/main/java/oracle/jdbc/provider/oson/sample/AccessJsonColumnUsingPOJOAndJsonProvider.java)**: 
  Demonstrates the usage of the Jackson OSON provider to serialize a Plain Old Java Object (POJO) to OSON 
  bytes in order to save it in a JSON column in the database and deserialize OSON bytes to 
  a POJO during retrieval. In this case, the JDBC Thin Driver invokes the provider to serialize/deserialize.
- **[AccessJsonColumnUsingHibernate](../ojdbc-provider-samples/src/main/java/oracle/jdbc/provider/oson/sample/AccessJsonColumnUsingHibernate.java)**: 
  Performs the same task as above using Hibernate. 
- **[NestedStructurePOJO](../ojdbc-provider-samples/src/main/java/oracle/jdbc/provider/oson/sample/NestedStructurePOJO.java)**:
  Shows how to store and  retrieve Java objects in JSON Collection tables.
- **[AccessJsonColumnUsingJacksonObjectNode](../ojdbc-provider-samples/src/main/java/oracle/jdbc/provider/oson/sample/AccessJsonColumnUsingJacksonObjectNode.java)**: 
  Demonstrates the usage of the Jackson OSON provider to serialize Jackson's ObjectNode 
  to OSON bytes for insertion and retrieval.
- **[AccessJsonColumnUsingPOJO](../ojdbc-provider-samples/src/main/java/oracle/jdbc/provider/oson/sample/AccessJsonColumnUsingPOJO.java)**: 
  Demonstrates how to use the Jackson OSON provider APIs to Serialize/Deserialize POJO and use JDBC
  to directly insert the OSON bytes.


