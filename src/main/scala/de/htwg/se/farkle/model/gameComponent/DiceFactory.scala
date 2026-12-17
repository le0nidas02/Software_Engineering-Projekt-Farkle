package de.htwg.se.farkle.model.gameComponent

// Factory Pattern: Wer Würfel braucht, kennt nur dieses Interface.
// Welche Würfel (fair oder gezinkt) erzeugt werden, entscheidet die konkrete Fabrik.
trait DiceFactory {
  def roll(): Dice
}
