package domain

import java.util.concurrent.TimeUnit
import scala.concurrent.duration.FiniteDuration
import scala.util.Random

object SimulationConfigFactory:
  private val random = Random()

  def make(): SimulationConfig =
    val minMs = Random.between(50, 300)
    val maxMs = Random.between(minMs + 50, minMs + 800)

    val minLatency = FiniteDuration(minMs.toLong, TimeUnit.MILLISECONDS)
    val maxLatency = FiniteDuration(maxMs.toLong, TimeUnit.MILLISECONDS)

    val failureRate = Random.between(0.0, 0.3)
    val timeoutRate = Random.between(0.0, 0.2)

    val low = BigDecimal(Random.between(50.0, 100.0))
    val high = BigDecimal(Random.between(low.toDouble + 5, low.toDouble + 50))
    val priceRange = PriceRange(Price(low), Price(high))

    SimulationConfig(
      minLatency,
      maxLatency,
      failureRate,
      timeoutRate,
      priceRange
    )