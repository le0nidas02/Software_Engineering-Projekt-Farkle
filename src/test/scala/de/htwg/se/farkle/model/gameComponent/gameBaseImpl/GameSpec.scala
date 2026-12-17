package de.htwg.se.farkle.model.gameComponent.gameBaseImpl

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import org.scalamock.scalatest.MockFactory
import de.htwg.se.farkle.model.gameComponent.{Dice, DiceFactory}

class GameSpec extends AnyWordSpec with MockFactory {
  "A Game" should {
    "start with 2 default players and active state" in {
      val game = Game()
      game.players.length should be(2)
      game.currentPlayer.name should be("Player 1")
      game.dice should be(empty)
      game.turnScore should be(0)
      game.activeDice should be(6)
    }
    
    "roll only the active amount of dice" in {
      val game = Game(activeDice = 4)
      val newGame = game.rollActive()
      newGame.dice.length should be(4)
      newGame.dice.foreach(d => d.value should (be >= 1 and be <= 6))
    }
    
    "roll with the dice of the current player" in {
      val onlySixes = new LoadedDice(Vector(0, 0, 0, 0, 0, 1))
      val onlyOnes = new LoadedDice(Vector(1, 0, 0, 0, 0, 0))
      val game = Game(players = Vector(Player("Heinrich", dice = onlySixes), Player("Hans", dice = onlyOnes)))

      game.rollActive().dice should be(List.fill(6)(Dice(6)))
      game.nextPlayer().rollActive().dice should be(List.fill(6)(Dice(1)))
    }

    "switch to the next player and reset turn state" in {
      val game = Game(turnScore = 500, activeDice = 2, dice = List(Dice(1)))
      val newGame = game.nextPlayer()
      
      newGame.currentPlayer.name should be("Player 2")
      newGame.turnScore should be(0)
      newGame.activeDice should be(6)
      newGame.dice should be(empty)
    }
    
    "loop back to player 1 when player 2 is done" in {
      val game = Game(currentPlayerIndex = 1)
      val newGame = game.nextPlayer()
      newGame.currentPlayer.name should be("Player 1")
    }
    "roll each active die once with the current player's dice factory (mocked)" in {
      val factory = mock[DiceFactory]
      (() => factory.roll()).expects().returns(Dice(5)).repeat(4)
      val game = Game(players = Vector(Player("Heinrich", dice = factory), Player("Hans")), activeDice = 4)
      game.rollActive().dice should be(List.fill(4)(Dice(5)))
    }

    "add the points of kept dice and set them aside" in {
      val game = Game(dice = List(Dice(1), Dice(5), Dice(2)), turnScore = 100, activeDice = 3)
      val newGame = game.keep(2, 150)
      newGame.turnScore should be(250)
      newGame.activeDice should be(1)
      newGame.dice should be(empty)
    }

    "give six dice again when all active dice are kept (Hot Dice)" in {
      Game(activeDice = 2).keep(2, 150).activeDice should be(6)
    }

    "add the turn score to the current player when banking" in {
      val game = Game(currentPlayerIndex = 1, turnScore = 350)
      val banked = game.bankTurnScore()
      banked.players.map(_.score) should be(Vector(0, 350))
      banked.currentPlayer.name should be("Player 2")
    }
  }
}
