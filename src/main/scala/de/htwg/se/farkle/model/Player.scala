package de.htwg.se.farkle.model

// Jeder Spieler hat seine eigenen Würfel (Factory), Standard sind faire Würfel
case class Player(name: String, score: Int = 0, dice: DiceFactory = FairDice) {
 // hilfsmethode für Punktezuweisung vom Spieler --> erstellt Kopie
  def addScore(points: Int): Player = copy(score = score + points)
}