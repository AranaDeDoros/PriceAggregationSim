package domain
import java.time.LocalDateTime
import scala.concurrent.duration.*

final case class ProductId(value: String) extends AnyVal

final case class Price(value: BigDecimal) extends AnyVal

final case class PriceRange(range: (Price, Price))

final case class ProviderName(value: String) extends AnyVal



final case class SimulationConfig(
                                   minLatency: FiniteDuration,
                                   maxLatency: FiniteDuration,
                                   failureRate: Double, // 0.0 → never fails, 1.0 → always fails
                                   timeoutRate: Double, // chance of timing out
                                   priceRange: PriceRange
                                 )


trait PriceProvider[F[_]]:
  def name: ProviderName

  def fetchPrice(productId: ProductId): F[Price]

//ERRORS
sealed abstract class ProviderError(
                                     msg: String,
                                     val occurredAt: LocalDateTime
                                   ) extends RuntimeException(msg)

final case class FailureError(
                               provider: String,
                               time: LocalDateTime
                             ) extends ProviderError(s"$provider failed", time)

final case class TimeOutError(
                               provider: String,
                               time: LocalDateTime
                             ) extends ProviderError(s"$provider timed out", time)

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
