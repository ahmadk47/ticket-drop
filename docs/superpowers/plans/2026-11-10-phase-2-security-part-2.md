# Phase 2 — Security Implementation Plan (Part 2: Task 3)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

Goal, architecture and Global Constraints: see Part 1 (`2026-11-10-phase-2-security-part-1.md`). They apply here unchanged.

---

### Task 3: Security module — JKS keys, JWT, password check, access rules, CORS

**Files:**
- Modify: `pom.xml` (dependencyManagement entry for `security`)
- Modify: `app/pom.xml` (add `<module>security</module>` before `controller`)
- Create: `app/security/pom.xml`
- Create: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/testsupport/TestKeyStores.kt`
- Create: `app/security/src/main/kotlin/com/pdl/ticketdrop/security/jwt/JwtProperties.kt`
- Create: `app/security/src/main/kotlin/com/pdl/ticketdrop/security/jwt/KeyStoreLoader.kt`
- Create: `app/security/src/main/kotlin/com/pdl/ticketdrop/security/jwt/JwtIssuer.kt`
- Create: `app/security/src/main/kotlin/com/pdl/ticketdrop/security/jwt/JwtConfig.kt`
- Create: `app/security/src/main/kotlin/com/pdl/ticketdrop/security/password/BCryptPasswordVerifier.kt`
- Create: `app/security/src/main/kotlin/com/pdl/ticketdrop/security/cors/CorsProperties.kt`
- Create: `app/security/src/main/kotlin/com/pdl/ticketdrop/security/cors/CorsConfig.kt`
- Create: `app/security/src/main/kotlin/com/pdl/ticketdrop/security/SecurityConfig.kt`
- Test: `app/security/src/test/kotlin/com/pdl/ticketdrop/security/jwt/KeyStoreLoaderTest.kt`
- Test: `app/security/src/test/kotlin/com/pdl/ticketdrop/security/jwt/JwtIssuerTest.kt`
- Test: `app/security/src/test/kotlin/com/pdl/ticketdrop/security/password/BCryptPasswordVerifierTest.kt`
- Test: `app/security/src/test/kotlin/com/pdl/ticketdrop/security/SecurityTestApplication.kt`
- Test: `app/security/src/test/kotlin/com/pdl/ticketdrop/security/SecurityConfigTest.kt`

**Interfaces:**
- Consumes: `TokenIssuerPort`, `PasswordVerifierPort`, `IssuedTokenDto`, `UserDto`, `UserRole` (Tasks 1–2).
- Produces:
  - `JwtProperties` bound from `ticketdrop.jwt.*`: `keystore-path`, `keystore-password`, `key-alias` (default `jwt`), `key-password`, `issuer` (default `ticket-drop`), `ttl` (default `PT30M`).
  - `CorsProperties` bound from `ticketdrop.cors.*`: `allowed-origins` (default `http://localhost:4200`), `max-age` (default `PT1H`).
  - Beans: `TokenIssuerPort` (= `JwtIssuer`), `PasswordVerifierPort` (= `BCryptPasswordVerifier`), `JwtDecoder`, `CorsConfigurationSource`, `SecurityFilterChain`. A `java.time.Clock` bean must be provided by the application (launcher already has one).
  - Access rules: `POST /auth/login`, `GET /events/**`, `/actuator/health`, `/error` public; `POST /events/*/reservations` and `/orders/**` need `ROLE_CUSTOMER`; `/admin/**` needs `ROLE_ADMIN`; everything else authenticated. Role comes from the JWT `role` claim (`JwtIssuer.ROLE_CLAIM`).
  - `TestKeyStores.createJwtKeyStore(dir: Path): Path` (JKS, alias `jwt`, store password `test-store-pass`, key password `test-key-pass`) for tests in any module.

- [ ] **Step 1: Module wiring**

Root `pom.xml`, inside `<dependencyManagement><dependencies>`, after the `dao` entry:

```xml
            <dependency>
                <groupId>com.pdl.ticketdrop.app</groupId>
                <artifactId>security</artifactId>
                <version>${revision}</version>
            </dependency>
```

`app/pom.xml` modules:

```xml
    <modules>
        <module>core</module>
        <module>app-test</module>
        <module>usecase</module>
        <module>dao</module>
        <module>service</module>
        <module>security</module>
        <module>controller</module>
        <module>launcher</module>
    </modules>
```

`app/security/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop.app</groupId>
        <artifactId>app</artifactId>
        <version>${revision}</version>
    </parent>

    <artifactId>security</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
        </dependency>

        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>app-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.jetbrains.kotlin</groupId>
                <artifactId>kotlin-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Test keystore helper (runs the JDK's `keytool`)**

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/testsupport/TestKeyStores.kt`

```kotlin
package com.pdl.ticketdrop.testsupport

import java.nio.file.Path

/** Creates throw-away JKS keystores for tests with the JDK's keytool. Never used outside tests. */
object TestKeyStores {
    const val ALIAS = "jwt"
    const val STORE_PASSWORD = "test-store-pass"
    const val KEY_PASSWORD = "test-key-pass"

    fun createJwtKeyStore(dir: Path): Path {
        val path = dir.resolve("jwt-test.jks")
        val keytool = Path.of(System.getProperty("java.home"), "bin", "keytool").toString()
        val process = ProcessBuilder(
            keytool, "-genkeypair", "-alias", ALIAS, "-keyalg", "RSA", "-keysize", "2048", "-validity", "1",
            "-dname", "CN=ticket-drop-test", "-storetype", "JKS", "-keystore", path.toString(),
            "-storepass", STORE_PASSWORD, "-keypass", KEY_PASSWORD,
        ).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { "keytool failed: $output" }
        return path
    }
}
```

- [ ] **Step 3: Write the failing key and token tests**

`app/security/src/test/kotlin/com/pdl/ticketdrop/security/jwt/KeyStoreLoaderTest.kt`

```kotlin
package com.pdl.ticketdrop.security.jwt

import com.pdl.ticketdrop.testsupport.TestKeyStores
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey

class KeyStoreLoaderTest {

    @TempDir
    lateinit var dir: Path

    @Test
    fun `loads the rsa key pair from a jks keystore`() {
        val path = TestKeyStores.createJwtKeyStore(dir)

        val keyPair = KeyStoreLoader.loadRsaKeyPair(
            path.toString(), TestKeyStores.STORE_PASSWORD, TestKeyStores.ALIAS, TestKeyStores.KEY_PASSWORD,
        )

        assertThat(keyPair.public).isInstanceOf(RSAPublicKey::class.java)
        assertThat(keyPair.private).isInstanceOf(RSAPrivateKey::class.java)
    }

    @Test
    fun `fails clearly for an unknown alias`() {
        val path = TestKeyStores.createJwtKeyStore(dir)

        assertThatThrownBy {
            KeyStoreLoader.loadRsaKeyPair(path.toString(), TestKeyStores.STORE_PASSWORD, "missing", TestKeyStores.KEY_PASSWORD)
        }.isInstanceOf(IllegalStateException::class.java).hasMessageContaining("missing")
    }
}
```

`app/security/src/test/kotlin/com/pdl/ticketdrop/security/jwt/JwtIssuerTest.kt`

```kotlin
package com.pdl.ticketdrop.security.jwt

import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.enums.UserRole
import com.pdl.ticketdrop.testsupport.TestKeyStores
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.Clock
import java.time.Duration

class JwtIssuerTest {

    @TempDir
    lateinit var dir: Path

    @Test
    fun `issues an rs256 token that the decoder accepts`() {
        val path = TestKeyStores.createJwtKeyStore(dir)
        val properties = JwtProperties(
            keystorePath = path.toString(),
            keystorePassword = TestKeyStores.STORE_PASSWORD,
            keyPassword = TestKeyStores.KEY_PASSWORD,
        )
        val config = JwtConfig()
        val keyPair = config.jwtKeyPair(properties)
        val issuer = JwtIssuer(config.jwtEncoder(keyPair), properties, Clock.systemUTC())

        val issued = issuer.issue(UserDto(1, "alice", "unused", UserRole.CUSTOMER))
        val jwt = config.jwtDecoder(keyPair, properties).decode(issued.token)

        assertThat(jwt.headers["alg"]).isEqualTo("RS256")
        assertThat(jwt.subject).isEqualTo("alice")
        assertThat(jwt.getClaimAsString(JwtIssuer.ROLE_CLAIM)).isEqualTo("CUSTOMER")
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("ticket-drop")
        assertThat(Duration.between(jwt.issuedAt, jwt.expiresAt)).isEqualTo(Duration.ofMinutes(30))
        assertThat(issued.expiresAt).isEqualTo(jwt.expiresAt)
    }
}
```

`app/security/src/test/kotlin/com/pdl/ticketdrop/security/password/BCryptPasswordVerifierTest.kt`

```kotlin
package com.pdl.ticketdrop.security.password

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class BCryptPasswordVerifierTest {

    private val verifier = BCryptPasswordVerifier()

    @Test
    fun `matches the dev seed hash and rejects a wrong password`() {
        val customerHash = "\$2a\$10\$cKvdeigDsdGGeQoHyz/fbOdHLwPLKrldEO4vi6Y/6Y06gf/9WMwhC"

        assertThat(verifier.matches("customer-pass", customerHash)).isTrue()
        assertThat(verifier.matches("wrong", customerHash)).isFalse()
    }
}
```

- [ ] **Step 4: Run tests to verify they fail**

Run: `mvn -q -pl app/security -am test`
Expected: compilation FAIL, `Unresolved reference 'KeyStoreLoader'`.

- [ ] **Step 5: JWT and password code**

`app/security/src/main/kotlin/com/pdl/ticketdrop/security/jwt/JwtProperties.kt`

```kotlin
package com.pdl.ticketdrop.security.jwt

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("ticketdrop.jwt")
data class JwtProperties(
    val keystorePath: String,
    val keystorePassword: String,
    val keyAlias: String = "jwt",
    val keyPassword: String,
    val issuer: String = "ticket-drop",
    val ttl: Duration = Duration.ofMinutes(30),
)
```

`app/security/src/main/kotlin/com/pdl/ticketdrop/security/jwt/KeyStoreLoader.kt`

```kotlin
package com.pdl.ticketdrop.security.jwt

import java.io.FileInputStream
import java.security.KeyPair
import java.security.KeyStore
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey

object KeyStoreLoader {

    fun loadRsaKeyPair(path: String, storePassword: String, alias: String, keyPassword: String): KeyPair {
        val keyStore = KeyStore.getInstance("JKS")
        FileInputStream(path).use { keyStore.load(it, storePassword.toCharArray()) }

        val privateKey = keyStore.getKey(alias, keyPassword.toCharArray()) as? RSAPrivateKey
            ?: throw IllegalStateException("No RSA private key with alias '$alias' in $path")
        val publicKey = keyStore.getCertificate(alias).publicKey as RSAPublicKey
        return KeyPair(publicKey, privateKey)
    }
}
```

`app/security/src/main/kotlin/com/pdl/ticketdrop/security/jwt/JwtIssuer.kt`

```kotlin
package com.pdl.ticketdrop.security.jwt

import com.pdl.ticketdrop.dto.auth.IssuedTokenDto
import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.port.TokenIssuerPort
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import java.time.Clock
import java.time.temporal.ChronoUnit

class JwtIssuer(
    private val encoder: JwtEncoder,
    private val properties: JwtProperties,
    private val clock: Clock,
) : TokenIssuerPort {

    override fun issue(user: UserDto): IssuedTokenDto {
        // JWT timestamps are whole seconds; truncate so the returned expiry equals the token's exp claim.
        val now = clock.instant().truncatedTo(ChronoUnit.SECONDS)
        val expiresAt = now.plus(properties.ttl)
        val claims = JwtClaimsSet.builder()
            .issuer(properties.issuer)
            .subject(user.username)
            .issuedAt(now)
            .expiresAt(expiresAt)
            .claim(ROLE_CLAIM, user.role.name)
            .build()
        val header = JwsHeader.with(SignatureAlgorithm.RS256).build()
        val token = encoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
        return IssuedTokenDto(token, expiresAt)
    }

    companion object {
        const val ROLE_CLAIM = "role"
    }
}
```

`app/security/src/main/kotlin/com/pdl/ticketdrop/security/jwt/JwtConfig.kt`

```kotlin
package com.pdl.ticketdrop.security.jwt

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.proc.SecurityContext
import com.pdl.ticketdrop.port.TokenIssuerPort
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import java.security.KeyPair
import java.security.interfaces.RSAPublicKey
import java.time.Clock

@Configuration
@EnableConfigurationProperties(JwtProperties::class)
class JwtConfig {

    @Bean
    fun jwtKeyPair(properties: JwtProperties): KeyPair = KeyStoreLoader.loadRsaKeyPair(
        properties.keystorePath, properties.keystorePassword, properties.keyAlias, properties.keyPassword,
    )

    @Bean
    fun jwtEncoder(jwtKeyPair: KeyPair): JwtEncoder {
        val rsaKey = RSAKey.Builder(jwtKeyPair.public as RSAPublicKey).privateKey(jwtKeyPair.private).build()
        return NimbusJwtEncoder(ImmutableJWKSet<SecurityContext>(JWKSet(rsaKey)))
    }

    @Bean
    fun jwtDecoder(jwtKeyPair: KeyPair, properties: JwtProperties): JwtDecoder =
        NimbusJwtDecoder.withPublicKey(jwtKeyPair.public as RSAPublicKey).build().apply {
            setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer))
        }

    @Bean
    fun tokenIssuer(jwtEncoder: JwtEncoder, properties: JwtProperties, clock: Clock): TokenIssuerPort =
        JwtIssuer(jwtEncoder, properties, clock)
}
```

`app/security/src/main/kotlin/com/pdl/ticketdrop/security/password/BCryptPasswordVerifier.kt`

```kotlin
package com.pdl.ticketdrop.security.password

import com.pdl.ticketdrop.port.PasswordVerifierPort
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component

@Component
class BCryptPasswordVerifier : PasswordVerifierPort {
    private val encoder = BCryptPasswordEncoder()

    override fun matches(rawPassword: String, passwordHash: String): Boolean = encoder.matches(rawPassword, passwordHash)
}
```

- [ ] **Step 6: Run the unit tests to verify they pass**

Run: `mvn -q -pl app/security -am test -Dtest='KeyStoreLoaderTest,JwtIssuerTest,BCryptPasswordVerifierTest' -Dsurefire.failIfNoSpecifiedTests=false`
Expected: `Tests run: 4, Failures: 0`.

- [ ] **Step 7: Write the failing access-rule and CORS test**

`app/security/src/test/kotlin/com/pdl/ticketdrop/security/SecurityTestApplication.kt`

```kotlin
package com.pdl.ticketdrop.security

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.context.annotation.Bean
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import java.security.Principal
import java.time.Clock

/** Minimal app for testing SecurityConfig: the real rules in front of stub endpoints. */
@SpringBootApplication
class SecurityTestApplication {

    @Bean
    fun clock(): Clock = Clock.systemUTC()
}

@RestController
class ProbeController {

    @GetMapping("/events")
    fun events() = "public"

    @PostMapping("/events/{eventId}/reservations")
    fun reserve(@PathVariable eventId: Long, principal: Principal) = principal.name

    @GetMapping("/admin/probe")
    fun admin() = "admin"
}
```

`app/security/src/test/kotlin/com/pdl/ticketdrop/security/SecurityConfigTest.kt`

```kotlin
package com.pdl.ticketdrop.security

import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.enums.UserRole
import com.pdl.ticketdrop.port.TokenIssuerPort
import com.pdl.ticketdrop.testsupport.TestKeyStores
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.options
import org.springframework.test.web.servlet.post
import java.nio.file.Files

@SpringBootTest(classes = [SecurityTestApplication::class])
@AutoConfigureMockMvc
class SecurityConfigTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val tokenIssuer: TokenIssuerPort,
) {

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun jwtKeystore(registry: DynamicPropertyRegistry) {
            val path = TestKeyStores.createJwtKeyStore(Files.createTempDirectory("security-test"))
            registry.add("ticketdrop.jwt.keystore-path") { path.toString() }
            registry.add("ticketdrop.jwt.keystore-password") { TestKeyStores.STORE_PASSWORD }
            registry.add("ticketdrop.jwt.key-password") { TestKeyStores.KEY_PASSWORD }
        }
    }

    private fun bearer(role: UserRole) = "Bearer " + tokenIssuer.issue(UserDto(1, "alice", "unused", role)).token

    @Test
    fun `event browsing is public`() {
        mockMvc.get("/events").andExpect { status { isOk() } }
    }

    @Test
    fun `reserving needs a token`() {
        mockMvc.post("/events/1/reservations").andExpect { status { isUnauthorized() } }
        mockMvc.post("/events/1/reservations") { header("Authorization", "Bearer not-a-jwt") }
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `customer can reserve and the principal is the token subject`() {
        mockMvc.post("/events/1/reservations") { header("Authorization", bearer(UserRole.CUSTOMER)) }
            .andExpect {
                status { isOk() }
                content { string("alice") }
            }
    }

    @Test
    fun `admin cannot reserve`() {
        mockMvc.post("/events/1/reservations") { header("Authorization", bearer(UserRole.ADMIN)) }
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun `admin area is for admins only`() {
        mockMvc.get("/admin/probe") { header("Authorization", bearer(UserRole.CUSTOMER)) }
            .andExpect { status { isForbidden() } }
        mockMvc.get("/admin/probe") { header("Authorization", bearer(UserRole.ADMIN)) }
            .andExpect { status { isOk() } }
    }

    @Test
    fun `cors preflight is allowed from the angular dev origin`() {
        mockMvc.options("/events/1/reservations") {
            header("Origin", "http://localhost:4200")
            header("Access-Control-Request-Method", "POST")
            header("Access-Control-Request-Headers", "Authorization, Content-Type")
        }.andExpect {
            status { isOk() }
            header { string("Access-Control-Allow-Origin", "http://localhost:4200") }
        }
    }

    @Test
    fun `cors preflight is rejected from other origins`() {
        mockMvc.options("/events/1/reservations") {
            header("Origin", "http://evil.example")
            header("Access-Control-Request-Method", "POST")
        }.andExpect { status { isForbidden() } }
    }
}
```

- [ ] **Step 8: Run test to verify it fails**

Run: `mvn -q -pl app/security -am test -Dtest=SecurityConfigTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL — without `SecurityConfig`, Boot's default security rejects `/events` with 401 and the CORS tests fail.

- [ ] **Step 9: CORS and security config**

`app/security/src/main/kotlin/com/pdl/ticketdrop/security/cors/CorsProperties.kt`

```kotlin
package com.pdl.ticketdrop.security.cors

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("ticketdrop.cors")
data class CorsProperties(
    val allowedOrigins: List<String> = listOf("http://localhost:4200"),
    val maxAge: Duration = Duration.ofHours(1),
)
```

`app/security/src/main/kotlin/com/pdl/ticketdrop/security/cors/CorsConfig.kt`

```kotlin
package com.pdl.ticketdrop.security.cors

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@Configuration
@EnableConfigurationProperties(CorsProperties::class)
class CorsConfig {

    @Bean
    fun corsConfigurationSource(properties: CorsProperties): CorsConfigurationSource {
        val config = CorsConfiguration().apply {
            allowedOrigins = properties.allowedOrigins
            allowedMethods = listOf("GET", "POST", "OPTIONS")
            allowedHeaders = listOf("Authorization", "Content-Type")
            allowCredentials = true
            maxAge = properties.maxAge.seconds
        }
        return UrlBasedCorsConfigurationSource().apply { registerCorsConfiguration("/**", config) }
    }
}
```

`app/security/src/main/kotlin/com/pdl/ticketdrop/security/SecurityConfig.kt`

```kotlin
package com.pdl.ticketdrop.security

import com.pdl.ticketdrop.security.jwt.JwtIssuer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.cors.CorsConfigurationSource

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity, corsConfigurationSource: CorsConfigurationSource): SecurityFilterChain =
        http
            .csrf { it.disable() }
            .cors { it.configurationSource(corsConfigurationSource) }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it.requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                    .requestMatchers(HttpMethod.GET, "/events", "/events/**").permitAll()
                    .requestMatchers("/actuator/health", "/error").permitAll()
                    .requestMatchers("/admin/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/events/*/reservations").hasRole("CUSTOMER")
                    .requestMatchers("/orders/**").hasRole("CUSTOMER")
                    .anyRequest().authenticated()
            }
            .oauth2ResourceServer { it.jwt { jwt -> jwt.jwtAuthenticationConverter(roleConverter()) } }
            .build()

    /** Maps the JWT `role` claim to a single Spring authority, e.g. ROLE_CUSTOMER. */
    private fun roleConverter() = JwtAuthenticationConverter().apply {
        setJwtGrantedAuthoritiesConverter { jwt ->
            listOfNotNull<GrantedAuthority>(
                jwt.getClaimAsString(JwtIssuer.ROLE_CLAIM)?.let { SimpleGrantedAuthority("ROLE_$it") },
            )
        }
    }
}
```

- [ ] **Step 10: Run all security tests**

Run: `mvn -q -pl app/security -am test`
Expected: BUILD SUCCESS; security module `Tests run: 11, Failures: 0` (2 + 1 + 1 + 7).

- [ ] **Step 11: Update overview and commit locally**

In `docs/PROJECT_OVERVIEW.md` Phase 2: tick "CORS for `http://localhost:4200`"; set state to "3 of 5 tasks done"; bump "Last updated".

```bash
git add pom.xml app/pom.xml app/security app/app-test docs/PROJECT_OVERVIEW.md
git commit -m "feat(security): add jks-backed jwt issuing, bcrypt check, role rules and cors"
```

Pause for review.

---

Next: Tasks 4–5 in `2026-11-10-phase-2-security-part-3.md`.
