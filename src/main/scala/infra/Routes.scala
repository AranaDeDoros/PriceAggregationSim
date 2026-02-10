package infra

import cats.effect.*
import domain.PriceProvider
import domain.fetchAllPartial
import domain.ProductId
import org.http4s.*
import org.http4s.dsl.io.*
import org.http4s.circe.*
import io.circe.generic.auto.*

object PriceRoutes:

  given EntityEncoder[IO, AggregateResponse] = jsonEncoderOf

  def routes(
              providers: List[PriceProvider[IO]]
            ): HttpRoutes[IO] =

    HttpRoutes.of[IO] {

      case GET -> Root / "price" / productId =>
        fetchAllPartial(providers, ProductId(productId))
          .map(toHttpResponse)
          .flatMap(Ok(_))
    }
