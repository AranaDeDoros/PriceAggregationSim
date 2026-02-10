package domain

object ValueObjects :
  
  sealed trait Rates
  case object MAX_SUCCESS_RATE extends Rates:
      def value = 1.0
  case object MIN_SUCCESS_RATE extends Rates:
    def value = 0.0