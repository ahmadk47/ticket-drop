# Phase 2 — Security Implementation Plan (Part 3: Tasks 4–5)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

Goal, architecture and Global Constraints: see Part 1 (`2026-11-10-phase-2-security-part-1.md`). They apply here unchanged.

---

### Task 4: Wire identity through the app — login endpoint, caller-owned orders, launcher

The caller now comes from `java.security.Principal` (the JWT subject). `customerRef` disappears from the reserve request, and an order can only be read by the customer who placed it; anyone else gets the same `404` as for a missing order.

**Files:**
- Modify: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/order/request/GetOrderUseCaseReq.kt`
- Modify: `app/core/src/main/kotlin/com/pdl/ticketdrop/service/OrderService.kt`
- Modify: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/order/GetOrderUseCaseImpl.kt`
- Modify: `app/service/src/main/kotlin/com/pdl/ticketdrop/service/OrderServiceImpl.kt`
- Modify: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/event/request/ReserveSeatsRequest.kt`
- Modify: `app/controller/src/main/kotlin/com/pdl/ticketdrop/formatter/event/ReserveSeatsRequestFormatter.kt`
- Modify: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/event/EventController.kt` (`reserveSeats`)
- Modify: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/order/OrderController.kt`
- Modify: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/exception/GlobalExceptionHandler.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/auth/AuthController.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/auth/request/LoginRequest.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/auth/response/LoginResponse.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/formatter/auth/LoginRequestFormatter.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/formatter/auth/LoginResponseFormatter.kt`
- Create: `app/service/src/main/kotlin/com/pdl/ticketdrop/service/AuthServiceImpl.kt` (+ test `app/service/src/test/kotlin/com/pdl/ticketdrop/service/AuthServiceImplTest.kt`), moved here from Task 2
- Modify: `app/launcher/pom.xml`, `TicketDropApplication.kt`, `UseCaseConfig.kt`, `application.yml`
- Test: `app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/order/GetOrderUseCaseImplTest.kt` (new), `EventUseCasesTest.kt`, `ServicesTest.kt`, `EventControllerTest.kt`, `OrderControllerTest.kt` (edits)
- Test: `app/controller/src/test/kotlin/com/pdl/ticketdrop/controller/auth/AuthControllerTest.kt` (new)
- Test: `app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/LauncherIntegrationTest.kt` (new base), `ReservationFlowTest.kt` (rewrite), `SecurityFlowTest.kt` (new)

**Interfaces:**
- Consumes: `AuthService`, `LoginUseCaseImpl`, `PasswordVerifierPort`, `TokenIssuerPort`, `InvalidCredentialsException` (Task 2); security beans and `TestKeyStores` (Task 3); `UserDao` (Task 1).
- Produces: `GetOrderUseCaseReq(orderId: Long, requesterRef: String)`; `OrderService.getOrder(orderId: Long, requesterRef: String)`; `ReserveSeatsRequest(seatIds)`; `ReserveSeatsRequestFormatter.format(eventId, request, customerRef)`; `POST /auth/login {username, password}` → `200 {accessToken, expiresAt, role}` | `400` | `401`.

- [ ] **Step 1: Write the failing ownership test**

`app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/order/GetOrderUseCaseImplTest.kt`

```kotlin
package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.fakedao.order.FakeOrderDao
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class GetOrderUseCaseImplTest {

    private val orderDao = FakeOrderDao()
    private val useCase = GetOrderUseCaseImpl(orderDao)
    private val orderId = orderDao.create(NewOrderDto(1, "alice", PriceDto(BigDecimal.TEN, "JOD"), emptyList()), Instant.EPOCH)

    @Test
    fun `owner reads the order`() {
        assertThat(useCase.execute(GetOrderUseCaseReq(orderId, "alice")).order.customerRef).isEqualTo("alice")
    }

    @Test
    fun `another customer gets not found`() {
        assertThatThrownBy { useCase.execute(GetOrderUseCaseReq(orderId, "bob")) }
            .isInstanceOf(NotFoundException::class.java)
            .hasMessage("Order $orderId not found")
    }
}
```

In `app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/event/EventUseCasesTest.kt` replace `GetOrderUseCaseReq(5)` with `GetOrderUseCaseReq(5, "alice")`.

Run: `mvn -q -pl app/usecase -am test -Dtest=GetOrderUseCaseImplTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: compilation FAIL, `No value passed for parameter` / too many arguments for `GetOrderUseCaseReq`.

- [ ] **Step 2: Ownership in core, use case and service**

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/order/request/GetOrderUseCaseReq.kt`

```kotlin
package com.pdl.ticketdrop.usecase.order.request

/** requesterRef = username of the caller; only the order's owner may read it. */
data class GetOrderUseCaseReq(val orderId: Long, val requesterRef: String)
```

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/order/GetOrderUseCaseImpl.kt`

```kotlin
package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import com.pdl.ticketdrop.usecase.order.response.GetOrderUseCaseRes

class GetOrderUseCaseImpl(private val orderDao: OrderDao) : GetOrderUseCase {
    override fun execute(request: GetOrderUseCaseReq): GetOrderUseCaseRes {
        // Someone else's order looks exactly like a missing one, so order ids can't be probed.
        val order = orderDao.findById(request.orderId)
            ?.takeIf { it.customerRef == request.requesterRef }
            ?: throw NotFoundException("Order ${request.orderId} not found")
        return GetOrderUseCaseRes(order)
    }
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/service/OrderService.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.order.OrderDto

interface OrderService {
    fun getOrder(orderId: Long, requesterRef: String): OrderDto
}
```

`app/service/src/main/kotlin/com/pdl/ticketdrop/service/OrderServiceImpl.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class OrderServiceImpl(private val getOrderUseCase: GetOrderUseCase) : OrderService {

    @Transactional(readOnly = true)
    override fun getOrder(orderId: Long, requesterRef: String): OrderDto =
        getOrderUseCase.execute(GetOrderUseCaseReq(orderId, requesterRef)).order
}
```

In `app/service/src/test/kotlin/com/pdl/ticketdrop/service/ServicesTest.kt` replace `orderService.getOrder(res.orderId)` with `orderService.getOrder(res.orderId, "alice")`.

Run: `mvn -q -pl app/service -am test`
Expected: BUILD SUCCESS (usecase 25 tests, service 3 tests).

- [ ] **Step 3: Write the failing controller tests**

`app/controller/src/test/kotlin/com/pdl/ticketdrop/controller/auth/AuthControllerTest.kt`

```kotlin
package com.pdl.ticketdrop.controller.auth

import com.pdl.ticketdrop.controller.standaloneMockMvc
import com.pdl.ticketdrop.enums.UserRole
import com.pdl.ticketdrop.exception.InvalidCredentialsException
import com.pdl.ticketdrop.formatter.auth.LoginRequestFormatter
import com.pdl.ticketdrop.formatter.auth.LoginResponseFormatter
import com.pdl.ticketdrop.service.AuthService
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.post
import java.time.Instant

class AuthControllerTest {

    private val authService = mockk<AuthService>()
    private val mockMvc = standaloneMockMvc(AuthController(authService, LoginRequestFormatter(), LoginResponseFormatter()))

    @Test
    fun `returns the token for valid credentials`() {
        every { authService.login(LoginUseCaseReq("customer1", "customer-pass")) } returns
            LoginUseCaseRes("jwt-value", Instant.parse("2026-11-10T10:30:00Z"), UserRole.CUSTOMER)

        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"customer1","password":"customer-pass"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("\$.accessToken") { value("jwt-value") }
            jsonPath("\$.expiresAt") { value("2026-11-10T10:30:00Z") }
            jsonPath("\$.role") { value("CUSTOMER") }
        }
    }

    @Test
    fun `maps invalid credentials to 401`() {
        every { authService.login(any()) } throws InvalidCredentialsException()

        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"customer1","password":"nope"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("\$.detail") { value("Invalid username or password") }
        }
    }
}
```

Edits in `app/controller/src/test/kotlin/com/pdl/ticketdrop/controller/event/EventControllerTest.kt`:
- add `import java.security.Principal` and, under `private val t = ...`, `private val alice = Principal { "alice" }`;
- in every `mockMvc.post("/events/...")` block insert `principal = alice` as the first line;
- request bodies: `{"seatIds":[7,8],"customerRef":"alice"}` → `{"seatIds":[7,8]}`, `{"seatIds":[1],"customerRef":"alice"}` → `{"seatIds":[1]}`, `{"customerRef":"alice"}` → `{}`.
  The mocked `ReserveSeatsUseCaseReq(..., "alice")` values stay the same — the name now comes from the principal.

Edits in `app/controller/src/test/kotlin/com/pdl/ticketdrop/controller/order/OrderControllerTest.kt`:
- add `import java.security.Principal` and `private val alice = Principal { "alice" }`;
- `orderService.getOrder(42)` → `orderService.getOrder(42, "alice")`, `orderService.getOrder(5)` → `orderService.getOrder(5, "alice")`;
- `mockMvc.get("/orders/42")` → `mockMvc.get("/orders/42") { principal = alice }`, same for `/orders/5`.

Run: `mvn -q -pl app/controller -am test`
Expected: compilation FAIL, `Unresolved reference 'AuthController'`.

- [ ] **Step 4: Controller code**

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/event/request/ReserveSeatsRequest.kt`

```kotlin
package com.pdl.ticketdrop.controller.event.request

/** The customer is the authenticated caller; it is not part of the payload. */
data class ReserveSeatsRequest(val seatIds: List<Long> = emptyList())
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/formatter/event/ReserveSeatsRequestFormatter.kt`

```kotlin
package com.pdl.ticketdrop.formatter.event

import com.pdl.ticketdrop.controller.event.request.ReserveSeatsRequest
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import org.springframework.stereotype.Component

@Component
class ReserveSeatsRequestFormatter {

    fun format(eventId: Long, request: ReserveSeatsRequest, customerRef: String) =
        ReserveSeatsUseCaseReq(eventId = eventId, eventSeatIds = request.seatIds, customerRef = customerRef)
}
```

`EventController.reserveSeats` (add `import java.security.Principal`):

```kotlin
    @PostMapping("/{eventId}/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    fun reserveSeats(
        @PathVariable eventId: Long,
        @RequestBody request: ReserveSeatsRequest,
        principal: Principal,
    ): ReservationResponse {
        val res = reservationService.reserve(reserveSeatsRequestFormatter.format(eventId, request, principal.name))
        return reservationResponseFormatter.format(res)
    }
```

`OrderController.getOrder` (add `import java.security.Principal`):

```kotlin
    @GetMapping("/{orderId}")
    fun getOrder(@PathVariable orderId: Long, principal: Principal): OrderResponse =
        orderResponseFormatter.format(orderService.getOrder(orderId, principal.name))
```

`GlobalExceptionHandler` — add the import `com.pdl.ticketdrop.exception.InvalidCredentialsException` and:

```kotlin
    @ExceptionHandler(InvalidCredentialsException::class)
    fun handleInvalidCredentials(e: InvalidCredentialsException) = problem(HttpStatus.UNAUTHORIZED, e)
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/auth/request/LoginRequest.kt`

```kotlin
package com.pdl.ticketdrop.controller.auth.request

data class LoginRequest(val username: String = "", val password: String = "")
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/auth/response/LoginResponse.kt`

```kotlin
package com.pdl.ticketdrop.controller.auth.response

import java.time.Instant

data class LoginResponse(val accessToken: String, val expiresAt: Instant, val role: String)
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/formatter/auth/LoginRequestFormatter.kt`

```kotlin
package com.pdl.ticketdrop.formatter.auth

import com.pdl.ticketdrop.controller.auth.request.LoginRequest
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import org.springframework.stereotype.Component

@Component
class LoginRequestFormatter {
    fun format(request: LoginRequest) = LoginUseCaseReq(request.username, request.password)
}
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/formatter/auth/LoginResponseFormatter.kt`

```kotlin
package com.pdl.ticketdrop.formatter.auth

import com.pdl.ticketdrop.controller.auth.response.LoginResponse
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes
import org.springframework.stereotype.Component

@Component
class LoginResponseFormatter {
    fun format(res: LoginUseCaseRes) = LoginResponse(res.accessToken, res.expiresAt, res.role.name)
}
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/auth/AuthController.kt`

```kotlin
package com.pdl.ticketdrop.controller.auth

import com.pdl.ticketdrop.controller.auth.request.LoginRequest
import com.pdl.ticketdrop.controller.auth.response.LoginResponse
import com.pdl.ticketdrop.formatter.auth.LoginRequestFormatter
import com.pdl.ticketdrop.formatter.auth.LoginResponseFormatter
import com.pdl.ticketdrop.service.AuthService
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/auth")
class AuthController(
    private val authService: AuthService,
    private val loginRequestFormatter: LoginRequestFormatter,
    private val loginResponseFormatter: LoginResponseFormatter,
) {

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): LoginResponse =
        loginResponseFormatter.format(authService.login(loginRequestFormatter.format(request)))
}
```

Run: `mvn -q -pl app/controller -am test`
Expected: BUILD SUCCESS; controller `Tests run: 10` (6 event + 2 order + 2 auth).

- [ ] **Step 4b: Write the failing auth service test** (moved here from Task 2)

`app/service/src/test/kotlin/com/pdl/ticketdrop/service/AuthServiceImplTest.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.enums.UserRole
import com.pdl.ticketdrop.fakedao.user.FakeUserDao
import com.pdl.ticketdrop.fakeport.auth.FakePasswordVerifier
import com.pdl.ticketdrop.fakeport.auth.FakeTokenIssuer
import com.pdl.ticketdrop.usecase.auth.LoginUseCaseImpl
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class AuthServiceImplTest {

    @Test
    fun `delegates login to the use case`() {
        val service = AuthServiceImpl(
            LoginUseCaseImpl(
                FakeUserDao(UserDto(1, "admin", "hash:pw", UserRole.ADMIN)),
                FakePasswordVerifier(),
                FakeTokenIssuer(Instant.EPOCH),
            ),
        )

        assertThat(service.login(LoginUseCaseReq("admin", "pw")).role).isEqualTo(UserRole.ADMIN)
    }
}
```

Run: `mvn -q -pl app/service -am test -Dtest=AuthServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: compilation FAIL, `Unresolved reference 'AuthServiceImpl'`.

Then create the service:

`app/service/src/main/kotlin/com/pdl/ticketdrop/service/AuthServiceImpl.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.auth.LoginUseCase
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuthServiceImpl(private val loginUseCase: LoginUseCase) : AuthService {

    @Transactional(readOnly = true)
    override fun login(request: LoginUseCaseReq): LoginUseCaseRes = loginUseCase.execute(request)
}
```

Run: `mvn -q -pl app/service -am test`
Expected: BUILD SUCCESS; usecase `Tests run: 25`, service `Tests run: 3`, all passing.

- [ ] **Step 5: Launcher wiring and config**

`app/launcher/pom.xml` — add to `<dependencies>`:

```xml
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>security</artifactId>
        </dependency>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>app-test</artifactId>
            <scope>test</scope>
        </dependency>
```

`TicketDropApplication` — add `"com.pdl.ticketdrop.security",` to `scanBasePackages`.

`UseCaseConfig` — add the imports `com.pdl.ticketdrop.dao.UserDao`, `com.pdl.ticketdrop.port.PasswordVerifierPort`, `com.pdl.ticketdrop.port.TokenIssuerPort`, `com.pdl.ticketdrop.usecase.auth.LoginUseCase`, `com.pdl.ticketdrop.usecase.auth.LoginUseCaseImpl`, and:

```kotlin
    @Bean
    fun loginUseCase(
        userDao: UserDao,
        passwordVerifier: PasswordVerifierPort,
        tokenIssuer: TokenIssuerPort,
    ): LoginUseCase = LoginUseCaseImpl(userDao, passwordVerifier, tokenIssuer)
```

`app/launcher/src/main/resources/application.yml` — replace the `ticketdrop:` block with:

```yaml
ticketdrop:
  hold-ttl: PT5M
  jwt:
    keystore-path: ${JWT_KEYSTORE_PATH:config/keystores/ticketdrop-jwt.jks}
    keystore-password: ${JWT_KEYSTORE_PASSWORD}
    key-alias: jwt
    key-password: ${JWT_KEY_PASSWORD}
    issuer: ticket-drop
    ttl: PT30M
  cors:
    allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:4200}
```

No password has a default: the app refuses to start until the keystore env vars are set (Task 5 script).

- [ ] **Step 6: Launcher tests**

`app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/LauncherIntegrationTest.kt`

```kotlin
package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.testsupport.TestKeyStores
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.context.annotation.Import
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.nio.file.Files

/** Shared Spring context: Postgres container, dev seed (incl. users), throw-away JWT keystore. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.liquibase.enabled=true",
        "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml",
        "spring.liquibase.contexts=dev",
    ],
)
@Import(PostgresTestConfig::class)
abstract class LauncherIntegrationTest {

    @Autowired
    protected lateinit var rest: TestRestTemplate

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun jwtKeystore(registry: DynamicPropertyRegistry) {
            val path = TestKeyStores.createJwtKeyStore(Files.createTempDirectory("launcher-test"))
            registry.add("ticketdrop.jwt.keystore-path") { path.toString() }
            registry.add("ticketdrop.jwt.keystore-password") { TestKeyStores.STORE_PASSWORD }
            registry.add("ticketdrop.jwt.key-password") { TestKeyStores.KEY_PASSWORD }
        }

        const val CUSTOMER_PASSWORD = "customer-pass"
        const val ADMIN_PASSWORD = "admin-pass"
    }

    protected fun login(username: String, password: String): String {
        val res = rest.postForEntity("/auth/login", mapOf("username" to username, "password" to password), Map::class.java)
        check(res.statusCode == HttpStatus.OK) { "login failed for $username: ${res.statusCode}" }
        return res.body!!["accessToken"] as String
    }

    protected fun withToken(token: String, body: Any? = null): HttpEntity<Any?> =
        HttpEntity(body, HttpHeaders().apply {
            setBearerAuth(token)
            contentType = MediaType.APPLICATION_JSON
        })
}
```

`app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/ReservationFlowTest.kt` (full replacement)

```kotlin
package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.SeatUnavailableException
import com.pdl.ticketdrop.service.EventService
import com.pdl.ticketdrop.service.ReservationService
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

class ReservationFlowTest(
    @Autowired private val reservationService: ReservationService,
    @Autowired private val eventService: EventService,
    @Autowired private val jdbc: JdbcTemplate,
) : LauncherIntegrationTest() {

    private fun reserve(token: String, vararg seatIds: Long) = rest.exchange(
        "/events/1/reservations", HttpMethod.POST, withToken(token, mapOf("seatIds" to seatIds.toList())), Map::class.java,
    )

    @Test
    fun `logged-in customer reserves and reads the pending order`() {
        val token = login("customer1", CUSTOMER_PASSWORD)

        val reserve = reserve(token, 10, 11)
        assertThat(reserve.statusCode).isEqualTo(HttpStatus.CREATED)
        val orderId = (reserve.body!!["orderId"] as Number).toLong()

        val order = rest.exchange("/orders/$orderId", HttpMethod.GET, withToken(token), Map::class.java)
        assertThat(order.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(order.body!!["status"]).isEqualTo("PENDING_PAYMENT")
        assertThat(order.body!!["customerRef"]).isEqualTo("customer1")
        assertThat((order.body!!["totalAmount"] as Number).toDouble()).isEqualTo(300.0)
        assertThat(eventService.getSeats(1).single { it.id == 10L }.status).isEqualTo(SeatStatus.HELD)
    }

    @Test
    fun `another customer cannot read the order`() {
        val orderId = (reserve(login("customer1", CUSTOMER_PASSWORD), 40).body!!["orderId"] as Number).toLong()

        val other = rest.exchange("/orders/$orderId", HttpMethod.GET, withToken(login("customer2", CUSTOMER_PASSWORD)), Map::class.java)

        assertThat(other.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }

    @Test
    fun `reserving a taken seat returns 409 and leaves no orphan order`() {
        reserve(login("customer1", CUSTOMER_PASSWORD), 20)
        val ordersBefore = jdbc.queryForObject("select count(*) from customer_order", Long::class.java)

        val conflict = reserve(login("customer2", CUSTOMER_PASSWORD), 21, 20)

        assertThat(conflict.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(conflict.body!!["seatIds"]).isEqualTo(listOf(20))
        assertThat(jdbc.queryForObject("select count(*) from customer_order", Long::class.java)).isEqualTo(ordersBefore)
        assertThat(jdbc.queryForObject("select status from event_seat where id = 21", String::class.java)).isEqualTo("FREE")
    }

    @Test
    fun `only one of 50 concurrent reservations for the same seat wins`() {
        val seatId = 30L
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(50)
        val results = (1..50).map { n ->
            pool.submit(Callable {
                start.await()
                try {
                    reservationService.reserve(ReserveSeatsUseCaseReq(1, listOf(seatId), "user-$n"))
                    true
                } catch (e: SeatUnavailableException) {
                    false
                }
            })
        }
        start.countDown()
        val wins = results.count { it.get() }
        pool.shutdown()

        assertThat(wins).isEqualTo(1)
        assertThat(
            jdbc.queryForObject("select count(*) from order_item where event_seat_id = ?", Long::class.java, seatId),
        ).isEqualTo(1)
    }

    @Test
    fun `event browsing is public`() {
        assertThat(rest.getForEntity("/events", List::class.java).statusCode).isEqualTo(HttpStatus.OK)
        assertThat(rest.getForEntity("/events/1/seats", List::class.java).body).hasSize(400)
        assertThat(rest.getForEntity("/events/999", Map::class.java).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }
}
```

`app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/SecurityFlowTest.kt`

```kotlin
package com.pdl.ticketdrop.launcher

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus

class SecurityFlowTest : LauncherIntegrationTest() {

    @Test
    fun `login with a wrong password is 401`() {
        val res = rest.postForEntity("/auth/login", mapOf("username" to "customer1", "password" to "wrong"), Map::class.java)

        assertThat(res.statusCode).isEqualTo(HttpStatus.UNAUTHORIZED)
    }

    @Test
    fun `admin login returns the admin role`() {
        val res = rest.postForEntity("/auth/login", mapOf("username" to "admin", "password" to ADMIN_PASSWORD), Map::class.java)

        assertThat(res.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(res.body!!["role"]).isEqualTo("ADMIN")
    }

    @Test
    fun `reserving without a token is 401`() {
        val res = rest.postForEntity("/events/1/reservations", mapOf("seatIds" to listOf(50)), Map::class.java)

        assertThat(res.statusCode).isEqualTo(HttpStatus.UNAUTHORIZED)
    }

    @Test
    fun `admin cannot reserve`() {
        val res = rest.exchange(
            "/events/1/reservations", HttpMethod.POST,
            withToken(login("admin", ADMIN_PASSWORD), mapOf("seatIds" to listOf(51))), Map::class.java,
        )

        assertThat(res.statusCode).isEqualTo(HttpStatus.FORBIDDEN)
    }

    @Test
    fun `customer is kept out of the admin area`() {
        val customer = rest.exchange("/admin/anything", HttpMethod.GET, withToken(login("customer1", CUSTOMER_PASSWORD)), Map::class.java)
        // No admin endpoint exists yet (Phase 3), so an admin gets past security and hits 404.
        val admin = rest.exchange("/admin/anything", HttpMethod.GET, withToken(login("admin", ADMIN_PASSWORD)), Map::class.java)

        assertThat(customer.statusCode).isEqualTo(HttpStatus.FORBIDDEN)
        assertThat(admin.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }
}
```

Run: `mvn -q -pl app/launcher -am test`
Expected: BUILD SUCCESS; launcher `Tests run: 10` (5 + 5).

- [ ] **Step 7: Full build, overview, commit**

Run: `mvn -q clean verify` → BUILD SUCCESS.

In `docs/PROJECT_OVERVIEW.md` Phase 2 tick: `POST /auth/login …`, `Spring Security resource server …`, `Orders tied to the logged-in user …`, `Security tests …`; state "4 of 5 tasks done"; bump "Last updated".

```bash
git add app docs/PROJECT_OVERVIEW.md
git commit -m "feat(auth): add login endpoint, caller-owned orders and secured launcher"
```

Pause for review.

---

### Task 5: Keystore script, `https` profile, local run, README

**Files:**
- Create: `scripts/generate-keystores.sh`
- Modify: `.gitignore`
- Create: `app/launcher/src/main/resources/application-https.yml`
- Modify: `README.md`, `docs/PROJECT_OVERVIEW.md`

- [ ] **Step 1: Ignore keystores**

Append to `.gitignore`:

```gitignore
config/keystores/
*.jks
```

- [ ] **Step 2: Keystore script**

`scripts/generate-keystores.sh` (make it executable: `chmod +x scripts/generate-keystores.sh`)

```bash
#!/usr/bin/env bash
# Generates the local JKS keystores plus an env file with random passwords. Output is gitignored.
set -euo pipefail

DIR="${1:-config/keystores}"
if [ -e "$DIR/keystores.env" ]; then
  echo "$DIR already has keystores; delete the folder to regenerate" >&2
  exit 1
fi
mkdir -p "$DIR"

password() { head -c 18 /dev/urandom | base64 | tr -d '/+='; }
JWT_STORE=$(password); JWT_KEY=$(password)
TLS_STORE=$(password); TLS_KEY=$(password)
MOCK_STORE=$(password); MOCK_KEY=$(password)
TRUST_STORE=$(password)

genkey() { # file alias storepass keypass dname [extension]
  keytool -genkeypair -alias "$2" -keyalg RSA -keysize 2048 -validity 365 -dname "$5" \
    -storetype JKS -keystore "$DIR/$1" -storepass "$3" -keypass "$4" ${6:+-ext "$6"} 2>/dev/null
}

genkey ticketdrop-jwt.jks   jwt          "$JWT_STORE"  "$JWT_KEY"  "CN=ticket-drop-jwt"
genkey ticketdrop-tls.jks   tls          "$TLS_STORE"  "$TLS_KEY"  "CN=localhost" "SAN=dns:localhost,ip:127.0.0.1"
genkey payment-mock-tls.jks payment-mock "$MOCK_STORE" "$MOCK_KEY" "CN=localhost" "SAN=dns:localhost,ip:127.0.0.1"

# The backend trusts the payment mock's certificate (used in Phase 3).
keytool -exportcert -rfc -alias payment-mock -keystore "$DIR/payment-mock-tls.jks" -storepass "$MOCK_STORE" \
  -file "$DIR/payment-mock.crt" 2>/dev/null
keytool -importcert -noprompt -alias payment-mock -file "$DIR/payment-mock.crt" \
  -storetype JKS -keystore "$DIR/ticketdrop-truststore.jks" -storepass "$TRUST_STORE" 2>/dev/null

ABS=$(cd "$DIR" && pwd)
cat > "$DIR/keystores.env" <<EOF
export JWT_KEYSTORE_PATH=$ABS/ticketdrop-jwt.jks
export JWT_KEYSTORE_PASSWORD=$JWT_STORE
export JWT_KEY_PASSWORD=$JWT_KEY
export TLS_KEYSTORE_PATH=$ABS/ticketdrop-tls.jks
export TLS_KEYSTORE_PASSWORD=$TLS_STORE
export TLS_KEY_PASSWORD=$TLS_KEY
export PAYMENT_MOCK_KEYSTORE_PATH=$ABS/payment-mock-tls.jks
export PAYMENT_MOCK_KEYSTORE_PASSWORD=$MOCK_STORE
export PAYMENT_MOCK_KEY_PASSWORD=$MOCK_KEY
export TRUSTSTORE_PATH=$ABS/ticketdrop-truststore.jks
export TRUSTSTORE_PASSWORD=$TRUST_STORE
EOF
chmod 600 "$DIR"/*

echo "Keystores written to $ABS"
echo "Load them with: source $DIR/keystores.env"
```

Run: `scripts/generate-keystores.sh && ls config/keystores && git status --short config`
Expected: four `.jks` files, `payment-mock.crt`, `keystores.env`; `git status` shows nothing under `config/` (ignored).

- [ ] **Step 3: `https` profile**

`app/launcher/src/main/resources/application-https.yml`

```yaml
server:
  port: ${HTTPS_PORT:8443}
  ssl:
    enabled: true
    key-store: ${TLS_KEYSTORE_PATH}
    key-store-type: JKS
    key-store-password: ${TLS_KEYSTORE_PASSWORD}
    key-alias: tls
    key-password: ${TLS_KEY_PASSWORD}
```

- [ ] **Step 4: Local run (HTTP, then HTTPS)**

```bash
mvn -q clean install -DskipTests
source config/keystores/keystores.env
docker compose up -d postgres
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop \
SPRING_DATASOURCE_USERNAME=ticketdrop SPRING_DATASOURCE_PASSWORD=ticketdrop \
SPRING_LIQUIBASE_CONTEXTS=dev \
java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar

java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar &
until curl -sf localhost:8090/events > /dev/null; do sleep 1; done
TOKEN=$(curl -s -X POST localhost:8090/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"customer1","password":"customer-pass"}' | python3 -c 'import sys,json; print(json.load(sys.stdin)["accessToken"])')
curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8090/events/1/reservations \
  -H 'Content-Type: application/json' -d '{"seatIds":[120]}'
curl -s -X POST localhost:8090/events/1/reservations -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"seatIds":[120]}'
kill %1

java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar --spring.profiles.active=https &
until curl -skf https://localhost:8443/events > /dev/null; do sleep 1; done
curl -sk https://localhost:8443/events
kill %1
```

Expected: the unauthenticated reserve prints `401`; the authenticated one returns JSON with `orderId`; the HTTPS profile serves the events list on `8443` (the existing migration adds `app_user` and the dev users without a DB reset).

- [ ] **Step 5: README**

Replace the "Run locally" and "Try it" sections of `README.md` with:

````markdown
## Run locally

```bash
scripts/generate-keystores.sh          # once: JKS keystores + random passwords (gitignored)
source config/keystores/keystores.env
mvn clean install
docker compose up -d postgres
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop \
SPRING_DATASOURCE_USERNAME=ticketdrop SPRING_DATASOURCE_PASSWORD=ticketdrop \
SPRING_LIQUIBASE_CONTEXTS=dev \
java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar                                # http://localhost:8090
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar --spring.profiles.active=https # https://localhost:8443
```

Dev users: `admin` / `admin-pass`, `customer1` and `customer2` / `customer-pass`. Tests need Docker (Testcontainers).

## Try it

```bash
TOKEN=$(curl -s -X POST localhost:8090/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"customer1","password":"customer-pass"}' | python3 -c 'import sys,json; print(json.load(sys.stdin)["accessToken"])')
curl -s localhost:8090/events
curl -s -X POST localhost:8090/events/1/reservations -H "Authorization: Bearer $TOKEN" \
     -H 'Content-Type: application/json' -d '{"seatIds":[100,101]}'
curl -s localhost:8090/orders/1 -H "Authorization: Bearer $TOKEN"
```
````

- [ ] **Step 6: Overview and commit**

In `docs/PROJECT_OVERVIEW.md`: tick the keystore script and the `https` profile items, mark Phase 2 done, set "Next up" to "Write the Phase 3 (Integration) plan", update "Running what exists today" to the README commands, bump "Last updated".

```bash
git add .gitignore scripts app/launcher/src/main/resources/application-https.yml README.md docs/PROJECT_OVERVIEW.md
git commit -m "feat(security): add keystore script and optional https profile"
```

Do not push. Pause for review.
