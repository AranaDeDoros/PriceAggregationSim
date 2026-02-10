package infra

import domain.*
import java.time.LocalDateTime

final case class PriceResponse(
                                provider: String,
                                price: BigDecimal
                              )

final case class ErrorResponse(
                                provider: String,
                                error: String,
                                at: LocalDateTime
                              )

final case class AggregateResponse(
                                    successes: List[PriceResponse],
                                    failures: List[ErrorResponse]
                                  )

def toHttpResponse(results: List[ProviderResult]): AggregateResponse =
  val successes = results.collect {
    case ProviderResult.Success(p, price) =>
      PriceResponse(p.value, price.value)
  }

  val failures = results.collect {
    case ProviderResult.Failure(p, err) =>
      ErrorResponse(p.value, err.getMessage, err.occurredAt)
  }

  AggregateResponse(successes, failures)
