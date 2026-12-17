package de.htwg.se.farkle.model.gameComponent.gameBaseImpl

import de.htwg.se.farkle.model.gameComponent.{Dice, GameInterface}

case class Game(
  players: Vector[Player] = Vector(Player("Player 1"), Player("Player 2")),
  currentPlayerIndex: Int = 0,
  dice: List[Dice] = List.empty,
  turnScore: Int = 0,
  activeDice: Int = 6 // Wie viele Würfel darf ich noch in die Hand nehmen?
) extends GameInterface {
  
  override def currentPlayer: Player = players(currentPlayerIndex)
  
  // Würfelt nur die noch aktiven Würfel neu aus, mit den Würfeln des aktuellen Spielers
  override def rollActive(): Game = {
    copy(dice = List.fill(activeDice)(currentPlayer.dice.roll()))
  }
  
  // Wechselt den Spieler und resettet die Runde
  override def nextPlayer(): Game = {
    copy(
      currentPlayerIndex = (currentPlayerIndex + 1) % players.length,
      turnScore = 0,
      activeDice = 6,
      dice = List.empty
    )
  }

  override def keep(keptDice: Int, points: Int): Game = {
    val left = activeDice - keptDice
    copy(
      turnScore = turnScore + points,
      activeDice = if (left == 0) 6 else left, // Hot Dice
      dice = List.empty
    )
  }

  override def bankTurnScore(): Game =
    copy(players = players.updated(currentPlayerIndex, currentPlayer.addScore(turnScore)))
}
