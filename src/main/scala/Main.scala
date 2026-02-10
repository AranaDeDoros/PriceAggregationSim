import cats.effect.{IO, IOApp}
import cats.syntax.all.catsSyntaxParallelTraverse1
import domain.*

import scala.concurrent.duration.DurationInt

object Main extends IOApp.Simple:

  val run: IO[Unit] =
    val rawProviders =
      (1 to 5).toList.map(n =>
        SimulatedProvider(ProviderName(s"provider-$n"), SimulationConfigFactory.make())
      )
    val providers =
      rawProviders.map { p =>
        RetryingProvider(
          underlying = p,
          maxRetries = 3,
          delay = 300.millis
        )
      }

    fetchAllPartial(providers, ProductId("prod1"))
      .flatMap { results =>
        val successes = results.collect {
          case ProviderResult.Success(p, price) => (p, price)
        }

        val failures = results.collect {
          case ProviderResult.Failure(p, err) => (p, err)
        }

        IO.println(s"SUCCESS: $successes") *>
          IO.println(s"FAILURES: $failures")
      }

//    fetchAll(providers, ProductId("prod1"))
//      .flatMap(prices => IO.println(s"RESULT: $prices"))




