package de.htwg.se.farkle.model.gameComponent

trait PlayerInterface {
  def name: String
  def score: Int
}

trait GameInterface {
  def players: Vector[PlayerInterface]
  def currentPlayer: PlayerInterface
  def dice: List[Dice]
  def turnScore: Int
  def activeDice: Int
  def rollActive(): GameInterface
  def nextPlayer(): GameInterface
  def keep(keptDice: Int, points: Int): GameInterface
  def bankTurnScore(): GameInterface
}
