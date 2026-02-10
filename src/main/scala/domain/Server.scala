package domain

import cats.effect.{IO, IOApp}
import org.http4s.ember.server.EmberServerBuilder
import com.comcast.ip4s.*
import infra.PriceRoutes

import scala.concurrent.duration.DurationInt

object Server extends IOApp.Simple:

  val run: IO[Unit] =
    val providers =
      (1 to 5).toList.map { n =>
        val raw =
          SimulatedProvider(
            ProviderName(s"provider-$n"),
            SimulationConfigFactory.make()
          )

        RetryingProvider(
          underlying = raw,
          maxRetries = 3,
          delay = 300.millis
        )
      }

    EmberServerBuilder
      .default[IO]
      .withHost(ipv4"0.0.0.0")
      .withPort(port"8080")
      .withHttpApp(
        PriceRoutes.routes(providers).orNotFound
      )
      .build
      .useForever
