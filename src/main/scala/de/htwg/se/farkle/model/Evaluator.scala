package de.htwg.se.farkle.model

trait Evaluator {
  def evaluate(dice: List[Dice]): Int

  // The scoring rules in words, for the help (each strategy explains its own rules)
  def rules: List[String] = Nil
}