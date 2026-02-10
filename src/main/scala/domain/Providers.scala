package domain

import cats.effect.*
import java.time.LocalDateTime
import scala.concurrent.duration.{DurationLong, FiniteDuration}
import scala.util.Random

final class SimulatedProvider(
                               val name: ProviderName,
                               config: SimulationConfig
                             ) extends PriceProvider[IO]:

  private val random = Random()

  override def fetchPrice(productId: ProductId): IO[Price] =
    val action = for
      latency <- randomLatency
      _       <- IO.println(s"[${name.value}] sleeping for $latency")
      _       <- IO.sleep(latency)

      _       <- maybeTimeout
      _       <- maybeFail

      price   <- randomPrice
      _       <- IO.println(s"[${name.value}] returning $price")
    yield Price(price)

    action.timeoutTo(
      400.millis,
      IO.raiseError(TimeOutError(name.value, LocalDateTime.now))
    )

  // ---- helpers ----------------------------------------------------

  private def randomLatency: IO[FiniteDuration] =
    IO {
      val min = config.minLatency.toMillis
      val max = config.maxLatency.toMillis
      Random.between(min, max).millis
    }

  private def maybeFail: IO[Unit] =
    IO.raiseWhen(random.nextDouble() < config.failureRate) {
      FailureError(name.value, LocalDateTime.now)
    }

  private def maybeTimeout: IO[Unit] =
    IO.raiseWhen(random.nextDouble() < config.timeoutRate) {
      TimeOutError(name.value, LocalDateTime.now)
    }

  private def randomPrice: IO[BigDecimal] =
    IO {
      val (low, high) = config.priceRange.range
      low.value + (high.value - low.value) * BigDecimal(random.nextDouble())
    }