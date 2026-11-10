# Design patterns (Head First Design Patterns)

| Pattern | Where | Why it fits |
|---|---|---|
| Strategy | `RetryPolicy` → `ExponentialBackoffRetryPolicy`, `NoRetryPolicy` | each handler picks its own retry behaviour; the dispatcher only calls the interface |
| Decorator | `Charge` → `OrderCharge` wrapped by `PromoCodeDiscount`, `ServiceFee` | price rules stack at runtime in any order without touching each other |
| Observer | seat events on `jms:topic:seat.events`; Angular signals / RxJS polling | publishers don't know their subscribers |
| Command | `InboundMessage` objects handled by `MessageHandler`s | requests become objects that can be queued, retried, logged and dead-lettered |
| Template Method | `TransportRouteBuilder.configure()` (final) → `onTransportFailure()`, `configureRoutes()` | every outbound route gets the same retry skeleton; subclasses fill in the steps |
| Adapter | `CamelPaymentPort`, `CamelSeatEventPort`, `CamelTicketExportPort`, `CamelAttendanceExportPort`, `*HibernateDao` | core ports stay framework-free; Camel / JPA are plugged in behind them |
| Facade | `*ServiceImpl` over use cases; `TicketApiService` in Angular | one simple entry point per feature, transactions in one place |
| Factory | `RetryPolicies.transientDataErrors()`, `DispatcherConfig.pool()` | creation rules (backoff, pool sizing, rejection policy) live in one place |
| Singleton | Kotlin `object`s: `TicketCodeGenerator`, `TransientErrors`, `KeyStoreLoader`, `NoRetryPolicy` | stateless helpers need exactly one instance |
| Proxy | Spring proxies around `@Service` / `@Transactional` beans | transactions are added without changing the services |
| Chain of Responsibility | `ReserveSeatsValidator` running `*Rule` validators; Angular HTTP interceptor | each rule checks one thing and the chain stops at the first failure |
