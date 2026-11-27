package de.htwg.se.farkle.model

case class Player(name: String, score: Int = 0) {
 // hilfsmethode für Punktezuweisung vom Spieler --> erstellt Kopie
  def addScore(points: Int): Player = copy(score = score + points)
}