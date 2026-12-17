package de.htwg.se.farkle.model.evaluatorComponent.evaluatorBaseImpl

import de.htwg.se.farkle.model.gameComponent.Dice
import de.htwg.se.farkle.model.evaluatorComponent.Evaluator

class KcdEvaluator extends Evaluator {

  override val rules: List[String] = List(
    "Eine 1: 100 Punkte",
    "Eine 5: 50 Punkte",
    "Drei gleiche: Augenzahl mal 100, zum Beispiel drei 4er: 400 Punkte",
    "Drei 1er: 1000 Punkte",
    "Jeder weitere gleiche Würfel verdoppelt: vier 4er: 800, fünf 4er: 1600, sechs 4er: 3200 Punkte",
    "Straße 1 bis 5: 500 Punkte",
    "Straße 2 bis 6: 750 Punkte",
    "Straße 1 bis 6: 1500 Punkte",
    "2, 3, 4 und 6 bringen einzeln keine Punkte"
  )
  
  override def evaluate(dice: List[Dice]): Int = {
    val values = dice.map(_.value).sorted

    if (values == List(1, 2, 3, 4, 5, 6)) 1500
    else if (values == List(1, 2, 3, 4, 5)) 500
    else if (values == List(2, 3, 4, 5, 6)) 750
    else {
      val counts = dice.groupBy(_.value).map { case (k, v) => (k, v.size) }
      counts.foldLeft(0) { case (score, (value, count)) =>
        score + scoreForGroup(value, count)
      }
    }
  }

  private def scoreForGroup(value: Int, count: Int): Int = {
    if (count >= 3) {
      val baseScore = if (value == 1) 1000 else value * 100
      val multiplier = 1 << (count - 3) 
      baseScore * multiplier
    } else {
      if (value == 1) count * 100
      else if (value == 5) count * 50
      else 0
    }
  }
}