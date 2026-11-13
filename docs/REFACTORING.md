# Refactoring log (Fowler, *Refactoring*)

Real code, not a kata. Every step kept all tests green and is its own commit.

| Smell | Refactoring | Commit |
|---|---|---|
| Large class: one 146-line `UseCaseConfig` wiring every feature | Extract Class → `ClockConfig`, `EventUseCaseConfig`, `ReservationUseCaseConfig`, `PaymentUseCaseConfig`, `AuthUseCaseConfig`, `ImportUseCaseConfig`, `AdminUseCaseConfig` | `dd706c7` |
| Duplicated code: "find or throw `NotFoundException`" in 7 use cases | Extract Function → `requireEvent`, `requireOrder`, `requireOwnedOrder` (`usecase/lookup/Lookups.kt`) | `332ecb3` |
| Primitive obsession: `"IN"` / `"OUT"` strings for log direction | Replace Primitive with Object → `IntegrationDirection` enum | `da75fd3` |
| Comments explaining unclear code | Extract Function / Rename so the name says it (`inDeadlockSafeOrder`, `nowInWholeSecondsLikeJwtClaims`, `processLimitAboveHostUidUsage`), then delete all comments | `199323f` |
| Conditional pricing logic about to grow (promo, fees) | Replace conditional with a Decorator chain of `Charge`s | `c88fa01` |
| Mysterious status changes spread across use cases | Conditional `updateStatus(from, to)` queries make every transition explicit and idempotent | `8275afe` |
| Speculative features nobody needed for the learning goals (sign-in, promo codes, attendance export, an unread seat-events topic) | Remove Dead Code: delete the features and the `security` / `messaging-integration-handler` modules, drop their tables with new changesets | this commit |
