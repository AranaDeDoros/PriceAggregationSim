# Price Aggregation Simulator (Cats Effect / Scala 3)

This project explores concurrent price aggregation using Cats Effect and structured concurrency in Scala 3.

It simulates multiple external price providers with:

* variable latency
* timeouts
* failures
* selective retries
* partial success aggregation

The goal is to contrast **effect-based concurrency** with traditional Future-based approaches and show why IO is better suited for non-trivial backend workflows.

## Stack
* Scala: 3.3.x
* Concurrency / Effects: Cats Effect 3
* Parallelism: parTraverse
* HTTP (optional edge): http4s (IO-native)
* Design style: effect-polymorphic core, failures modeled explicitly

## Core Abstractions

### PriceProvider
```scala
trait PriceProvider[F[_]]:
  def name: ProviderName
  def fetchPrice(productId: ProductId): F[Price]
```
Each provider represents an external system (API, database, service) and may:
* succeed
* timeout
* fail

Failures are raised in the effect (`IO`), not returned as values.

---

## Parallel Fetch (fail-fast)
`fetchAll` runs all providers in parallel and fails fast if any provider fails.
```scala
def fetchAll(
providers: List[PriceProvider[IO]],
productId: ProductId
): IO[List[Price]] =
providers.parTraverse(_.fetchPrice(productId))
```
### Semantics
All providers run concurrently
First failure cancels remaining fibers
Suitable for workflows where all results are required


## Parallel Fetch with Partial Results
`fetchAllPartial` runs all providers in parallel but keeps successes and failures.

### Result model
```scala
sealed trait ProviderResult
object ProviderResult:
final case class Success(
provider: ProviderName,
price: Price
) extends ProviderResult

final case class Failure(
provider: ProviderName,
error: ProviderError
) extends ProviderResult
```

### Safe fetch
```scala
def fetchSafe(
  provider: PriceProvider[IO],
  productId: ProductId
): IO[ProviderResult] =
  provider.fetchPrice(productId)
    .map(price =>
      ProviderResult.Success(provider.name, price)
    )
    .handleError {
      case e: ProviderError =>
        ProviderResult.Failure(provider.name, e)
    }
```

### Aggregation
```scala
def fetchAllPartial(
  providers: List[PriceProvider[IO]],
  productId: ProductId
): IO[List[ProviderResult]] =
  providers.parTraverse(p => fetchSafe(p, productId))
```

### Semantics
* All providers run concurrently
* Individual failures do not cancel siblings
* Always returns a result
* Suitable for search, aggregation, or pricing scenarios

### Timeouts and Retries
* Timeouts are implemented using IO.timeout, which cancels the running fiber
* Retries are applied only to timeout errors
* Retry logic is implemented as a decorator, not inside providers

This preserves separation of concerns and structured concurrency guarantees.

Futures vs IO (Design Rationale)
IO is used in the core to model concurrency, retries, timeouts, and cancellation

Future (if used at all) is limited to framework boundaries (e.g. HTTP controllers)

This avoids:
* ghost computations
* uncancellable work
* implicit thread usage
* tangled error handling
