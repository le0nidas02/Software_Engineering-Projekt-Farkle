package de.htwg.se.farkle.model.evaluatorComponent

import de.htwg.se.farkle.model.gameComponent.Dice

trait Evaluator {
  def evaluate(dice: List[Dice]): Int

  // Die Wertungsregeln in Worten, für die Hilfe (jede Strategie erklärt ihre eigenen Regeln)
  def rules: List[String] = Nil
}