# Oracle JDBC Driver Extensions

Implementations of service provider interfaces (SPIs) that extend the
Oracle JDBC Driver for integration with cloud services and other specialized
APIs. These SPI implementations are referred as "providers" for short.

Each module of this project will integrate Oracle JDBC with a different
technology.

<h3>Cloud Platform Integration</h3>
<dl>
<dt><a href="ojdbc-provider-oci/README.md">Oracle JDBC OCI Providers</a></dt>
<dd>Providers for integration with Oracle Cloud Infrastructure (OCI).</dd>
<dt><a href="ojdbc-provider-azure/README.md">Oracle JDBC Azure Providers</a></dt>
<dd>Providers for integration with Microsoft Azure</dd>
<dt><a href="ojdbc-provider-gcp/README.md">Oracle JDBC GCP Providers</a></dt>
<dd>Providers for integration with Google Cloud Platform</dd>
<dt><a href="ojdbc-provider-hashicorp/README.md">Oracle JDBC HashiCorp Providers</a></dt>
<dd>Providers for integration with Hashicorp</dd>
<dt><a href="ojdbc-provider-aws/README.md">Oracle JDBC AWS Providers</a></dt>
<dd>Providers for integration with AWS</dd>
</dl>
<h3>Library and Framework Integration</h3>
<dl>
<dt><a href="ojdbc-provider-observability/README.md">Oracle JDBC Observability Provider</a></dt>
<dd>Provider for integration with Open Telemetry and Java Flight Recorder.</dd>
<dt><a href="ucp-provider-observability/README.md">Oracle UCP Observability Providers</a></dt>
<dd>Providers for UCP monitoring with Open Telemetry and Java Flight Recorder.</dd>
<dt><a href="ojdbc-provider-jackson-oson/README.md">Oracle JDBC Jackson OSON</a></dt>
<dd>Provider for <a href="https://docs.oracle.com/en/database/oracle/oracle-database/23/adjsn/json-in-oracle-database.html#GUID-A8A58B49-13A5-4F42-8EA0-508951DAE0BB">OSON</a> through the JACKSON APIs. 
This provider can be used for seamless integration of applications that use the JACKSON APIs with the Oracle JSON type.</dd>
<dt><a href="ojdbc-provider-pkl/README.md">Oracle JDBC Pkl Parser</a></dt>
<dd>Parser for integration with Pkl that can be used by providers</dd>
<dt><a href="ojdbc-provider-spring/README.md">Oracle JDBC Spring Providers</a></dt>
<dd>Providers for integration with Spring</dd>
<dt><a href="ojdbc-provider-nimbus/README.md">Oracle JDBC Nimbus Providers</a></dt>
<dd>Providers for integration with the Nimbus OAuth 2.0 SDK with OpenID Connect
extensions</dd>
</dl>
Visit any of the links above to learn about providers which are available for 
a particular platform.

## General Information

Starting in the 23.3 release, the Oracle JDBC Driver defines SPIs for providing
the driver with connection properties and other resources. The SPIs are defined
in the newly added `oracle.jdbc.spi` package. At runtime, the driver will locate
implementations of these interfaces using
[java.util.ServiceLoader](https://docs.oracle.com/javase/8/docs/api/java/util/ServiceLoader.html).

The Oracle JDBC Driver Extensions project is focused on implementing these SPIs
for integration with widely used services, such as cloud computing platforms.

There are two general types of providers in this project:
<dl>
<dt>Centralized Config Providers</dt>
<dd>
A Centralized Config Provider provides Oracle JDBC with all the information it 
needs to create a database connection, including a connection string, user
credentials, and connection properties.
</dd>
<dt>Resource Providers</dt>
<dd>
A Resource Provider provides Oracle JDBC with an individual piece of 
information, such as a connection string, a username, or a password. Providers
of this type may use high level objects to represent a resource, such as an 
<code>SSLContext</code> that contains keys, certificates, and other information 
for TLS communication.
</dd>
</dl>

## General Usage

When a provider is present in a JVM's class path, Oracle JDBC can be configured
to use it.

The providers are designed to be added into an existing system without requiring
code changes. This means that no application code needs to be modified, and
no updates are required for the various frameworks, libraries, and tools that
consume the JDBC driver.

The requirements for using a provider are:
<ul>
<li>The class path includes the provider's jar.</li>
<li>The class path includes Oracle JDBC 23.7 or newer.</li>
<li>Oracle JDBC is configured to use the provider.</li>
</ul>

The next sections describe how Oracle JDBC is configured to use the two general
types of providers.

### Using a Centralized Config Provider

A Centralized Config Provider is identified and configured by a JDBC URL of the
following form:
<pre>
jdbc:oracle:thin:@config-{provider-name}://[path][?parameters]
</pre>
For example, the URL below identifies and configures the Centralized Config Provider for Azure:
<pre>
jdbc:oracle:thin:@config-azure://myappconfig?key=/sales_app1/&label=dev
</pre>

URLs of this form may be used with any framework, library, or tool that already
accepts a JDBC URL. For instance, the URL might appear in the
application.properties file of a Spring application:

```properties
spring.datasource.url=jdbc:oracle:thin:@config-azure://myappconfig?key=/sales_app1/&label=dev
```

### Using Resource Providers

Providers of individual resources are identified and configured using connection
properties of the following form:

```
oracle.jdbc.provider.{resource-type}={provider-name}
oracle.jdbc.provider.{resource-type}.{parameter-name}={parameter-value}
```

For example, the connection properties below would identify and configure the
OAUTH Token Provider for OCI:

```properties
oracle.jdbc.provider.accessToken=ojdbc-provider-oci-token
oracle.jdbc.provider.accessToken.scope=urn:oracle:db::id::ocid1.compartment.oc1..aaaaaaaajx2fpr7szach4vpdsjegvkbjirronlnwkxiivwmp6qfrissxgyia
```

These connection properties can appear in a
[connection properties file](https://docs.oracle.com/en/database/oracle/oracle-database/23/jajdb/oracle/jdbc/OracleConnection.html#CONNECTION_PROPERTY_CONFIG_FILE),
or anywhere else that JDBC connection properties might be configured.

## Installation

Providers are installed by declaring a dependency on one or more modules of
this project:

[ojdbc-provider-oci](ojdbc-provider-oci/README.md#installation)

[ojdbc-provider-azure](ojdbc-provider-azure/README.md#installation)

[ojdbc-provider-hashicorp](ojdbc-provider-hashicorp/README.md#installation)

[ojdbc-provider-aws](ojdbc-provider-aws/README.md#installation)

[ojdbc-provider-gcp](ojdbc-provider-gcp/README.md#installation)

[ucp-provider-observability](ucp-provider-observability/README.md#installation)

[ojdbc-provider-jackson-oson](ojdbc-provider-jackson-oson/README.md#installation)

[ojdbc-provider-pkl](ojdbc-provider-pkl/README.md#installation)

[ojdbc-provider-spring](ojdbc-provider-spring/README.md#installation)


Each module listed above is distributed on the Maven Central Repository as a
separate jar file. Coordinates can be found by visiting the links above.

### Oracle JDBC Driver Dependency

The providers in this project are extensions of the Oracle JDBC driver and
do not include the driver itself. Every module declares the Oracle JDBC
driver (`ojdbc17`) as a `provided` dependency, which means:

- The driver is **not** added to your application as a transitive dependency.
- Your application must declare its own Oracle JDBC driver, such as `ojdbc17`,
  `ojdbc11`, or `ojdbc17`, depending on your Java version.
- You do **not** need to exclude `ojdbc17` when using a different driver.

For example:

```xml
<!-- The provider module -->
<dependency>
  <groupId>com.oracle.database.jdbc</groupId>
  <artifactId>ojdbc-provider-azure</artifactId>
  <version>${ojdbc-extensions.version}</version>
</dependency>

<!-- Your own Oracle JDBC driver -->
<dependency>
  <groupId>com.oracle.database.jdbc</groupId>
  <artifactId>ojdbc17</artifactId>
  <version>${oracle.jdbc.version}</version>
</dependency>
```

#### Choosing a driver version

Each release of this project is built and tested against a specific version
of the Oracle JDBC driver. Using that version or a newer one is recommended,
because most providers rely on driver APIs that are not available in older versions.

To find the driver version used by a given release, look at the `jdbc.version`
property in the parent pom of that release:

- On Maven Central:
  `https://repo1.maven.org/maven2/com/oracle/database/jdbc/ojdbc-extensions/<version>/ojdbc-extensions-<version>.pom`
- On GitHub: the [`pom.xml`](pom.xml) file at the tag of that release.

## Examples

Examples for Oracle JDBC Driver Extensions can be found at [ojdbc-provider-samples/src/main/java](./ojdbc-provider-samples/src/main/java)

## Help

Are you having trouble with Oracle JDBC Driver Extensions? We want to help!

For help programming with Oracle JDBC Driver Extensions:

- Ask questions on Stack Overflow tagged with [[ojdbc-providers]](https://stackoverflow.com/tags/ojdbc-providers).
  The development team monitors Stack Overflow regularly.
- Ask a question on Discord channel #java_jdbc.

Issues may be opened as described in our [contribution guide](./CONTRIBUTING.md).

## Contributing

This project welcomes contributions from the community. Before submitting a pull
request, please [review our contribution guide](./CONTRIBUTING.md)

## Security

Please consult the [security guide](./SECURITY.md) for our responsible security
vulnerability disclosure process

## Building from Source

For general usage, it is not necessary to compile and build the whole project.
Pre-built artifacts are available on Maven Central.

If you want to try out the latest changes, this project can be built with:
```sh
mvn clean install -DskipTests
```
The command above will publish jars to your local Maven cache.

## License

Copyright (c) 2023 Oracle and/or its affiliates. Released under the Universal Permissive License v1.0 as shown at <https://oss.oracle.com/licenses/upl/>.