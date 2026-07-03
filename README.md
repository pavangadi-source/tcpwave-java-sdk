<p align="center"><b>TCPWave Java SDK</b></p>
<h3 align="center">One client for 2,200+ DDI &amp; ADC REST operations</h3>
<p align="center">DNS · DHCP · IPAM · ADC — driven from the JVM, on the platform's own API-first terms.</p>

---

A zero-bloat client for the TCPWave REST surface (`/tims/rest`): Java 17's
`HttpClient`, Jackson for JSON, and both authentication models the platform
supports — session token or mutual-TLS client certificate (the same model
TCPWave's vRA and ServiceNow integrations use).

## Install

```xml
<dependency>
  <groupId>com.tcpwave</groupId>
  <artifactId>tcpwave-sdk</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Authenticate

```java
// Session token (header defaults to TIMS_SESSION_TOKEN)
TcpwaveClient tw = TcpwaveClient.withToken("https://ipam.example.com", token);

// or mutual TLS from a PKCS#12 keystore
TcpwaveClient tw = TcpwaveClient.withClientCert(
        "https://ipam.example.com", "/path/client.p12", password);
```

## Provision in 20 lines

```java
tw.put("v2/subnet", Map.of("address","10.40.8.0","mask",24,
        "organization_name","Acme","name","branch-042"));

tw.put("v2/object", Map.of("address","10.40.8.10","name","core-sw-042",
        "subnet_address","10.40.8.0","organization_name","Acme"));

tw.post("scope/create", Map.of("name","branch-042-pool",
        "subnet_address","10.40.8.0","start_address","10.40.8.100",
        "end_address","10.40.8.200","organization_name","Acme"));

tw.post("zone/autoForceSync", Map.of("zone_name","acme.internal"));
```

## Every endpoint

`get / post / put` reach all 2,200+ operations documented in your appliance's
Swagger UI (Help → REST API). Errors raise `TcpwaveException` with the HTTP
status and raw body.

## License

MIT © TCPWave — https://www.tcpwave.com
