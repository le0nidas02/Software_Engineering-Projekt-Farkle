package de.htwg.se.farkle.controller.controllerComponent.controllerBaseImpl

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import de.htwg.se.farkle.controller.controllerComponent.GameStatus
import de.htwg.se.farkle.model.gameComponent.{Dice, GameInterface}
import de.htwg.se.farkle.model.gameComponent.gameBaseImpl.{Game, Player}
import de.htwg.se.farkle.model.evaluatorComponent.{Evaluator, EvaluatorMocks}
import de.htwg.se.farkle.model.evaluatorComponent.evaluatorBaseImpl.KcdEvaluator
import de.htwg.se.farkle.util.Observer

class ControllerSpec extends AnyWordSpec with EvaluatorMocks {
  def scoringEvaluator = evaluatorScoring(100)
  def zeroEvaluator = evaluatorScoring(0)
  def firstRollBust() = evaluatorBustingFirstRoll()

  "A Controller" should {
    
    "notify its observers after rolling the dice and change to KeepingState" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      var notified = false
      controller.add(new Observer { override def update(): Unit = notified = true })
      
      controller.rollDice()
      notified should be(true)
      controller.game.dice.length should be(6)
      // Nach einem gültigen Wurf müssen wir im KeepingState sein
      controller.state.isInstanceOf[KeepingState] should be(true)
    }

    "keep selected dice, evaluate them, update the turn score, and transition back to RollingState" in {
      val game = Game(dice = List(Dice(1), Dice(5), Dice(2), Dice(3)))
      val controller = new Controller(game, new KcdEvaluator())
      
      // WICHTIG: Wir versetzen den Controller manuell in den passenden Zustand für diesen Test
      controller.state = new KeepingState()
      
      controller.keep(List(1, 2)) // Behalte Würfel 1 und 5
      
      controller.game.turnScore should be(150)
      controller.game.activeDice should be(4)
      // Nach dem Behalten wechselt der Zustand wieder zu RollingState (bereit für den nächsten Wurf oder Bank)
      controller.state.isInstanceOf[RollingState] should be(true)
    }

    "trigger Hot Dice and reset active dice to 6 if all dice are kept" in {
      val game = Game(dice = List(Dice(1)), activeDice = 1)
      val controller = new Controller(game, new KcdEvaluator())
      
      controller.state = new KeepingState()
      controller.keep(List(1))
      
      controller.game.activeDice should be(6)
    }

    "bank the current turn score to the player and switch turns" in {
      val game = Game(
        players = Vector(Player("P1", 1000), Player("P2", 0)),
        turnScore = 300,
        currentPlayerIndex = 0
      )
      val controller = new Controller(game, scoringEvaluator)
      
      controller.bank()
      
      controller.game.players(0).score should be(1300)
      controller.game.currentPlayer.name should be("P2")
      controller.game.turnScore should be(0)
    }

    "roll automatically for the next player after banking" in {
      val controller = new Controller(Game(turnScore = 300), scoringEvaluator)
      controller.bank()
      controller.game.currentPlayer.name should be("Player 2")
      controller.game.dice.length should be(6)
      controller.state.isInstanceOf[KeepingState] should be(true)
    }

    "undo banking and the automatic roll in one step" in {
      val controller = new Controller(Game(turnScore = 300), scoringEvaluator)
      controller.bank()
      controller.undo()
      controller.game.currentPlayer.name should be("Player 1")
      controller.game.turnScore should be(300)
      controller.game.dice should be(empty)
    }

    "switch to the next player and roll for them if a bust (Farkle) is rolled" in {
      // Dank Strategy Pattern: nur der erste Wurf ist ein Bust
      val controller = new Controller(Game(), firstRollBust())
      
      controller.rollDice()
      
      // Der Zug muss sofort zum nächsten Spieler gewechselt haben, der schon gewürfelt hat
      controller.game.currentPlayer.name should be("Player 2")
      controller.game.dice.length should be(6)
      controller.state.isInstanceOf[KeepingState] should be(true)
    }

    "let the following player roll by hand if the automatic roll is a bust too" in {
      val controller = new Controller(Game(), zeroEvaluator)
      
      controller.rollDice()
      
      // Player 1 Bust, automatischer Wurf von Player 2 Bust: Player 1 würfelt selbst
      controller.game.currentPlayer.name should be("Player 1")
      controller.game.dice should be(empty)
      controller.state.isInstanceOf[RollingState] should be(true)
    }

    "ignore keep in RollingState" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      controller.state = new RollingState()
      controller.keep(List(1))
      // Es darf nichts passiert sein
      controller.game.turnScore should be(0) 
    }

    "ignore keep if selection evaluates to 0 points" in {
      val game = Game(dice = List(Dice(2), Dice(3))) // Weder 2 noch 3 geben einzeln Punkte
      val controller = new Controller(game, new KcdEvaluator())
      controller.state = new KeepingState()
      
      controller.keep(List(1, 2)) 
      
      // Zug muss geblockt werden (points == 0)
      controller.game.turnScore should be(0)
    }

    "ignore bank in RollingState if turnScore is 0" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      controller.state = new RollingState()
      controller.bank()
      // Spieler darf nicht gewechselt haben, da er keine Punkte zum Sichern hatte
      controller.game.currentPlayer.name should be("Player 1")
    }

    "ignore rollDice in KeepingState" in {
      val controller = new Controller(Game(dice = List(Dice(1))), new KcdEvaluator())
      controller.state = new KeepingState()
      controller.rollDice()
      // Würfel dürfen sich nicht verändert haben
      controller.game.dice.length should be(1)
    }

    "ignore bank in KeepingState" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      controller.state = new KeepingState()
      controller.bank()
      // Spieler darf nicht gewechselt haben, da er im falschen Zustand ist
      controller.game.currentPlayer.name should be("Player 1")
    }

    "support undo and redo" in {
      val game = Game(dice = List(Dice(1), Dice(5), Dice(2), Dice(3)))
      val controller = new Controller(game, new KcdEvaluator())
      controller.state = new KeepingState()
  
      // 1. Aktion ausführen
      controller.keep(List(1, 2))
      controller.game.turnScore should be(150)
      controller.state.isInstanceOf[RollingState] should be(true)
  
      // 2. Undo (Zeit zurückdrehen)
      controller.undo()
      controller.game.turnScore should be(0) 
      controller.state.isInstanceOf[KeepingState] should be(true)
  
      // 3. Redo (Zeit wieder vordrehen)
      controller.redo()
      controller.game.turnScore should be(150)
      controller.state.isInstanceOf[RollingState] should be(true)
    }

    "support undo and redo with SetCommand" in {
      val game = Game(dice = List(Dice(1), Dice(5), Dice(2), Dice(3)))
      val controller = new Controller(game, new KcdEvaluator())
      controller.state = new KeepingState()
      
      // 1. Aktion ausführen (doStep im Command wird gerufen)
      controller.keep(List(1, 2))
      controller.game.turnScore should be(150)
      
      // 2. Undo (undoStep im Command wird gerufen)
      controller.undo()
      controller.game.turnScore should be(0) 
      
      // 3. Redo (redoStep im Command wird gerufen)
      controller.redo()
      controller.game.turnScore should be(150)
      
      // 4. Leeres Undo/Redo provozieren (um die Coverage der leeren Listen zu füllen)
      controller.undo()
      controller.undo() // Sollte nichts abstürzen
      controller.redo()
      controller.redo() // Sollte nichts abstürzen
    }

    "report its status so the views can tell the player what happened" when {
      "a game starts" in {
        new Controller(Game(), new KcdEvaluator()).gameStatus should be(GameStatus.Idle)
      }

      "the dice were rolled" in {
        val controller = new Controller(Game(), scoringEvaluator)
        controller.rollDice()
        controller.gameStatus should be(GameStatus.Rolled)
      }

      "a bust was rolled, keeping the rolled dice visible" in {
        val controller = new Controller(Game(), firstRollBust())
        controller.rollDice()
        controller.gameStatus match {
          case GameStatus.Bust("Player 1", dice, None) => dice.length should be(6)
          case other                                   => fail(s"expected Bust of Player 1, got $other")
        }
      }

      "two busts in a row were rolled, keeping both rolls visible" in {
        val controller = new Controller(Game(), zeroEvaluator)
        controller.rollDice()
        controller.gameStatus match {
          case GameStatus.Bust("Player 2", _, Some(GameStatus.Bust("Player 1", _, None))) =>
          case other => fail(s"expected two busts, got $other")
        }
      }

      "the automatic roll after banking was a bust" in {
        val controller = new Controller(Game(turnScore = 300), zeroEvaluator)
        controller.bank()
        controller.game.currentPlayer.name should be("Player 1")
        controller.game.players(0).score should be(300)
        controller.gameStatus match {
          case GameStatus.Bust("Player 2", _, None) =>
          case other => fail(s"expected Bust of Player 2, got $other")
        }
      }

      "dice were kept" in {
        val controller = new Controller(Game(dice = List(Dice(1), Dice(5), Dice(2))), new KcdEvaluator())
        controller.state = new KeepingState()
        controller.keep(List(1, 2))
        controller.gameStatus should be(GameStatus.Kept(150))
      }

      "an invalid selection was ignored" in {
        val controller = new Controller(Game(dice = List(Dice(2), Dice(3))), new KcdEvaluator())
        controller.state = new KeepingState()
        controller.keep(List(1, 2))
        controller.gameStatus should be(GameStatus.InvalidKeep)
      }

      "the turn score was banked" in {
        val controller = new Controller(Game(turnScore = 300), scoringEvaluator)
        controller.bank()
        controller.gameStatus should be(GameStatus.Banked("Player 1", 300))
      }

      "keep was used before rolling" in {
        val controller = new Controller(Game(), new KcdEvaluator())
        controller.keep(List(1))
        controller.gameStatus should be(GameStatus.RollFirst)
      }

      "bank was used without points" in {
        val controller = new Controller(Game(), new KcdEvaluator())
        controller.bank()
        controller.gameStatus should be(GameStatus.NothingToBank)
      }

      "roll or bank was used before keeping dice" in {
        val controller = new Controller(Game(dice = List(Dice(1))), new KcdEvaluator())
        controller.state = new KeepingState()
        controller.rollDice()
        controller.gameStatus should be(GameStatus.KeepFirst)
        controller.bank()
        controller.gameStatus should be(GameStatus.KeepFirst)
      }

      "a step was undone or redone" in {
        val controller = new Controller(Game(turnScore = 300), new KcdEvaluator())
        controller.bank()
        controller.undo()
        controller.gameStatus should be(GameStatus.Undone)
        controller.redo()
        controller.gameStatus should be(GameStatus.Redone)
      }
    }

    "preview the points of a selection without changing the game" when {
      val game = Game(dice = List(Dice(1), Dice(5), Dice(2), Dice(1)))

      "the selection is legal" in {
        val controller = new Controller(game, new KcdEvaluator())
        controller.state = new KeepingState()
        controller.previewPoints(List(1, 2)) should be(150)
        controller.previewPoints(List(1, 2, 4)) should be(250)
        controller.game should be(game)
      }

      "a selected die brings no points" in {
        new Controller(game, new KcdEvaluator()).previewPoints(List(1, 3)) should be(0)
      }

      "nothing or a die that does not exist is selected" in {
        val controller = new Controller(game, new KcdEvaluator())
        controller.previewPoints(Nil) should be(0)
        controller.previewPoints(List(9)) should be(0)
      }
    }

    "explain the rules of a turn and the scoring rules of its evaluator" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      controller.rules.head should be("Nach jedem Wurf muss mindestens ein Würfel behalten werden, der Punkte bringt.")
      controller.rules should contain("Eine 1: 100 Punkte")
      controller.rules.takeRight(controller.evaluator.rules.length) should be(controller.evaluator.rules)
    }

    "end the game for all views on quit" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      var notified = false
      controller.add(new Observer { override def update(): Unit = notified = true })
      controller.quit()
      controller.gameStatus should be(GameStatus.Quit)
      notified should be(true)
    }

    "notify its observers even if an action is not allowed" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      var notified = false
      controller.add(new Observer { override def update(): Unit = notified = true })
      controller.bank()
      notified should be(true)
    }
  }
  "A Controller with a mocked GameInterface" should {
    "let the game set the kept dice aside and continue with the game it returns" in {
      val game = mock[GameInterface]
      val afterKeep = mock[GameInterface]
      (() => game.dice).expects().returns(List(Dice(1), Dice(3))).anyNumberOfTimes()
      game.keep.expects(1, 100).returns(afterKeep).once()

      val controller = new Controller(game, new KcdEvaluator())
      controller.state = new KeepingState()
      controller.keep(List(1))
      controller.game should be theSameInstanceAs afterKeep
      controller.gameStatus should be(GameStatus.Kept(100))
    }

    "bank in the game, pass to the next player and roll for them, in this order" in {
      val game = mock[GameInterface]
      val banked = mock[GameInterface]
      val next = mock[GameInterface]
      val rolled = mock[GameInterface]
      (() => game.turnScore).expects().returns(300).anyNumberOfTimes()
      (() => game.currentPlayer).expects().returns(Player("Heinrich")).anyNumberOfTimes()
      inSequence {
        (() => game.bankTurnScore()).expects().returns(banked).once()
        (() => banked.nextPlayer()).expects().returns(next).once()
        (() => next.rollActive()).expects().returns(rolled).once()
      }
      (() => rolled.dice).expects().returns(List(Dice(1))).anyNumberOfTimes()

      val controller = new Controller(game, new KcdEvaluator())
      controller.bank()
      controller.game should be theSameInstanceAs rolled
      controller.gameStatus should be(GameStatus.Banked("Heinrich", 300))
    }
  }

  "A Controller with a mocked Evaluator" should {
    "ask the evaluator for the selection and for each die left out of it" in {
      val evaluator = mock[Evaluator]
      evaluator.evaluate.expects(List(Dice(1), Dice(5))).returns(150).once()
      evaluator.evaluate.expects(List(Dice(5))).returns(50).once()
      evaluator.evaluate.expects(List(Dice(1))).returns(100).once()
      val controller = new Controller(Game(dice = List(Dice(1), Dice(5), Dice(2))), evaluator)
      controller.previewPoints(List(1, 2)) should be(150)
    }

    "reject a selection with a die that does not change the score" in {
      val evaluator = mock[Evaluator]
      evaluator.evaluate.expects(List(Dice(1), Dice(2))).returns(100).once()
      evaluator.evaluate.expects(List(Dice(2))).returns(0).once()
      evaluator.evaluate.expects(List(Dice(1))).returns(100).once()
      val controller = new Controller(Game(dice = List(Dice(1), Dice(2))), evaluator)
      controller.previewPoints(List(1, 2)) should be(0)
    }

    "not ask the evaluator at all for an empty selection" in {
      val evaluator = mock[Evaluator]
      evaluator.evaluate.expects(*).never()
      new Controller(Game(dice = List(Dice(1))), evaluator).previewPoints(Nil) should be(0)
    }
  }
}
