package de.htwg.se.farkle.model

import scala.util.Random

// Factory Pattern: Wer Würfel braucht, kennt nur dieses Interface.
// Welche Würfel (fair oder gezinkt) erzeugt werden, entscheidet die konkrete Fabrik.
trait DiceFactory {
  def roll(): Dice
}

// Normale, faire Würfel: jede Augenzahl hat die Wahrscheinlichkeit 1/6
object FairDice extends DiceFactory {
  private val random = new Random
  override def roll(): Dice = Dice(random.between(1, 7))
}

// Gezinkte Würfel wie in Kingdom Come: weights(0) gilt für die 1, weights(5) für die 6.
// Beispiel: Vector(3, 1, 1, 1, 3, 1) -> 1 und 5 fallen jeweils mit 3/10 statt 1/6
class LoadedDice(val weights: Vector[Int], random: Random = new Random) extends DiceFactory {
  require(weights.length == 6, "Es braucht genau 6 Gewichte (für die Augen 1 bis 6)")
  require(weights.forall(_ >= 0), "Gewichte dürfen nicht negativ sein")
  require(weights.sum > 0, "Mindestens ein Gewicht muss größer als 0 sein")

  // Kumulierte Obergrenzen, z. B. (3,1,1,1,3,1) -> (3,4,5,6,9,10)
  private val limits: Vector[Int] = weights.scanLeft(0)(_ + _).tail

  override def roll(): Dice = {
    val r = random.nextInt(weights.sum)
    Dice(limits.indexWhere(r < _) + 1)
  }
}

object LoadedDice {
  // Glückswürfel: Einsen und Fünfen (die Punkte bringen) fallen häufiger
  def lucky(): LoadedDice = new LoadedDice(Vector(3, 1, 1, 1, 3, 1))
}
