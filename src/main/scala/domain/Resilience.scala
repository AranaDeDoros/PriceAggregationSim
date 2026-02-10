package domain
import cats.effect.*
import cats.implicits.catsSyntaxParallelTraverse1
import domain.{Price, PriceProvider, ProductId, ProviderError, ProviderName, ProviderResult, TimeOutError}

import scala.concurrent.duration.*

def retryOnTimeout[A](
                       fa: IO[A],
                       maxRetries: Int,
                       delay: FiniteDuration
                     ): IO[A] =

  def loop(attempt: Int): IO[A] =
    fa.handleErrorWith {
      case _: TimeOutError if attempt < maxRetries =>
        IO.println(s"Retrying after timeout (attempt ${attempt + 1})") *>
          IO.sleep(delay) *>
          loop(attempt + 1)

      case e =>
        IO.raiseError(e)
    }

  loop(0)


final class RetryingProvider(
                              underlying: PriceProvider[IO],
                              maxRetries: Int,
                              delay: FiniteDuration
                            ) extends PriceProvider[IO]:

  val name: ProviderName = underlying.name

  override def fetchPrice(productId: ProductId): IO[Price] =
    retryOnTimeout(
      underlying.fetchPrice(productId),
      maxRetries,
      delay
    )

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

def requireAtLeast(
                    n: Int,
                    results: List[ProviderResult]
                  ): IO[List[(ProviderName, Price)]] =
  val successes = results.collect {
    case ProviderResult.Success(p, price) => (p, price)
  }

  if successes.size >= n then IO.pure(successes)
  else IO.raiseError(new RuntimeException("Not enough providers"))

def fetchAll(
              providers: List[PriceProvider[IO]],
              productId: ProductId
            ): IO[List[Price]] = {
  providers.parTraverse(_.fetchPrice(productId))
}

def fetchAllPartial(
                     providers: List[PriceProvider[IO]],
                     productId: ProductId
                   ): IO[List[ProviderResult]] =
  providers.parTraverse(p => fetchSafe(p, productId))
