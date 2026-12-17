package de.htwg.se.farkle.model.gameComponent.gameBaseImpl

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import scala.util.Random
import de.htwg.se.farkle.model.gameComponent.Dice

class DiceFactoryImplSpec extends AnyWordSpec {

  // Zufall mit festen Werten, damit die Grenzen der Gewichte genau testbar sind
  class FixedRandom(values: Int*) extends Random {
    private val it = values.iterator
    override def nextInt(n: Int): Int = it.next()
  }

  "FairDice" should {
    "only roll values between 1 and 6" in {
      val values = List.fill(1000)(FairDice.roll().value)
      values.foreach(v => v should (be >= 1 and be <= 6))
      values.toSet should be(Set(1, 2, 3, 4, 5, 6))
    }
  }

  "LoadedDice" should {
    "map random numbers to the weighted eye counts" in {
      // Gewichte (2,1,1,1,1,1): Zahlen 0 und 1 -> 1, danach je eine Zahl pro Auge
      val dice = new LoadedDice(Vector(2, 1, 1, 1, 1, 1), new FixedRandom(0, 1, 2, 3, 4, 5, 6))
      List.fill(7)(dice.roll().value) should be(List(1, 1, 2, 3, 4, 5, 6))
    }
    "never roll an eye count with weight 0" in {
      val onlyFives = new LoadedDice(Vector(0, 0, 0, 0, 1, 0))
      List.fill(100)(onlyFives.roll().value).toSet should be(Set(5))

      val onesOrSixes = new LoadedDice(Vector(1, 0, 0, 0, 0, 1))
      List.fill(200)(onesOrSixes.roll().value).toSet should be(Set(1, 6))
    }
    "roll favoured values more often" in {
      val lucky = new LoadedDice(Vector(3, 1, 1, 1, 3, 1), new Random(42))
      val values = List.fill(10000)(lucky.roll().value)
      values.count(_ == 1) should be > values.count(_ == 2) * 2
      values.count(_ == 5) should be > values.count(_ == 6) * 2
    }
    "keep its weights" in {
      new LoadedDice(Vector(1, 2, 3, 4, 5, 6)).weights should be(Vector(1, 2, 3, 4, 5, 6))
    }
    "reject invalid weights" in {
      an[IllegalArgumentException] should be thrownBy new LoadedDice(Vector(1, 1, 1))
      an[IllegalArgumentException] should be thrownBy new LoadedDice(Vector(1, 1, 1, 1, 1, -1))
      an[IllegalArgumentException] should be thrownBy new LoadedDice(Vector(0, 0, 0, 0, 0, 0))
    }
    "offer lucky dice that favour ones and fives" in {
      LoadedDice.lucky().weights should be(Vector(3, 1, 1, 1, 3, 1))
    }
  }
}
