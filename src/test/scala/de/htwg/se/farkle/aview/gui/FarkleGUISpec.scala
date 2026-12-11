package de.htwg.se.farkle.aview.gui

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import de.htwg.se.farkle.controller.{Controller, KeepingState, GameStatus}
import de.htwg.se.farkle.model.{Game, Dice}

class FarkleGUISpec extends AnyWordSpec {
  "A FarkleGUI" should {
    "update labels correctly" in {
      val controller = new Controller(Game())
      val gui = new FarkleGUI(controller)
      gui.update()
      gui.turnLabel.text should include("Player 1")
    }

    "trigger roll on button click" in {
      // Wir bauen einen falschen Evaluator, der immer 100 Punkte gibt (verhindert zufälligen Bust!)
      val winEvaluator = new de.htwg.se.farkle.model.Evaluator {
        override def evaluate(dice: List[Dice]): Int = 100
      }
      val controller = new Controller(Game(), winEvaluator)
      val gui = new FarkleGUI(controller)
      
      gui.rollButton.peer.doClick()
      
      // Jetzt liegen garantiert immer 6 Würfel auf dem Tisch
      controller.game.dice.length should be(6)
    }

    "trigger keep on button click for all selected dice" in {
      val controller = new Controller(Game(dice = List(Dice(1), Dice(5), Dice(2))))
      controller.state = new KeepingState()
      val gui = new FarkleGUI(controller)
      
      // Wir wählen Würfel 1 (Wert 1) und Würfel 2 (Wert 5) manuell aus
      gui.dicePanel.selectedIndices += 1
      gui.dicePanel.selectedIndices += 2
      
      // Klick auf den Keep-Button schickt beide gleichzeitig ab
      gui.keepButton.peer.doClick()
      
      // 100 Punkte (für die 1) + 50 Punkte (für die 5) = 150 Punkte!
      controller.game.turnScore should be(150)
    }

    "trigger bank on button click" in {
      val scoringEvaluator = new de.htwg.se.farkle.model.Evaluator {
        override def evaluate(dice: List[Dice]): Int = 100
      }
      val controller = new Controller(Game(), scoringEvaluator)
      controller.game = controller.game.copy(turnScore = 100)
      val gui = new FarkleGUI(controller)
      gui.bankButton.peer.doClick()
      controller.game.currentPlayer.name should be("Player 2")
    }

    "trigger undo and redo via menu actions" in {
      val controller = new Controller(Game())
      val gui = new FarkleGUI(controller)
      gui.undoAction.apply()
      gui.redoAction.apply()
      controller.game.turnScore should be(0)
    }

    "trigger exit via menu action without crashing" in {
      val controller = new Controller(Game())
      val gui = new FarkleGUI(controller)
      gui.exitAction.apply()
      gui.visible should be(false)
      // Beenden ends the whole game, not only the window
      controller.gameStatus should be(GameStatus.Quit)
      controller.subscribers should not contain (gui)
    }

    "only close itself and stop observing the controller when the window is closed" in {
      val controller = new Controller(Game())
      val gui = new FarkleGUI(controller)
      gui.visible = true
      gui.closeOperation()
      gui.visible should be(false)
      // The window's X only closes the GUI, the game goes on in the TUI
      controller.gameStatus should not be (GameStatus.Quit)
      controller.subscribers should not contain (gui)
    }

    "show error label on invalid keep" in {
        val controller = new Controller(Game(dice = List(Dice(1), Dice(2))))
        controller.state = new KeepingState()
        val gui = new FarkleGUI(controller)

        gui.dicePanel.selectedIndices += 1 // Dice(1) -> valid
        gui.dicePanel.selectedIndices += 2 // Dice(2) -> invalid (blinder Passagier)

        gui.keepButton.peer.doClick()
        gui.infoLabel.text should include("Ungültig")
    }

    "show hot dice label when all active dice are kept" in {
        val controller = new Controller(Game(dice = List(Dice(1)), activeDice = 1))
        controller.state = new KeepingState()
        val gui = new FarkleGUI(controller)

        gui.dicePanel.selectedIndices += 1
        gui.keepButton.peer.doClick()
        gui.infoLabel.text should include("HOT DICE")
    }
    "not show hot dice when dice are left after keeping" in {
        val controller = new Controller(Game(dice = List(Dice(1), Dice(2), Dice(3)), activeDice = 3))
        controller.state = new KeepingState()
        val gui = new FarkleGUI(controller)

        gui.dicePanel.selectedIndices += 1
        gui.keepButton.peer.doClick()
        controller.game.turnScore should be(100)
        gui.infoLabel.text should not include ("HOT DICE")
    }
    "show a bust with the rolled dice" in {
        val firstRollBust = new de.htwg.se.farkle.model.Evaluator {
          var calls = 0
          override def evaluate(dice: List[Dice]): Int = { calls += 1; if (calls == 1) 0 else 100 }
        }
        val controller = new Controller(Game(), firstRollBust)
        val gui = new FarkleGUI(controller)

        controller.rollDice()
        val bust = controller.gameStatus.asInstanceOf[de.htwg.se.farkle.controller.GameStatus.Bust]
        gui.infoLabel.text should include("Bust bei Player 1")
        gui.infoLabel.text should include("gewürfelt: " + bust.dice.map(_.value).mkString(", "))
        gui.turnLabel.text should include("Player 2")
    }
    "show both busts if the automatic roll is a bust too" in {
        val zeroEvaluator = new de.htwg.se.farkle.model.Evaluator {
          override def evaluate(dice: List[Dice]): Int = 0
        }
        val controller = new Controller(Game(), zeroEvaluator)
        val gui = new FarkleGUI(controller)

        controller.rollDice()
        gui.infoLabel.text should include("Bust bei Player 1")
        gui.infoLabel.text should include("Bust bei Player 2")
    }
    "show the points the selected dice would bring" in {
        val controller = new Controller(Game(dice = List(Dice(1), Dice(5), Dice(2))))
        controller.state = new KeepingState()
        val gui = new FarkleGUI(controller)
        gui.estimateLabel.text should be("Punkte für die Auswahl: 0")

        gui.dicePanel.diceButtons(0).peer.doClick()
        gui.estimateLabel.text should be("Punkte für die Auswahl: 100")
        gui.dicePanel.diceButtons(1).peer.doClick()
        gui.estimateLabel.text should be("Punkte für die Auswahl: 150")
    }
    "show 0 estimated points for an illegal selection" in {
        val controller = new Controller(Game(dice = List(Dice(1), Dice(5), Dice(2))))
        controller.state = new KeepingState()
        val gui = new FarkleGUI(controller)

        gui.dicePanel.diceButtons(0).peer.doClick()
        gui.dicePanel.diceButtons(2).peer.doClick()
        gui.estimateLabel.text should be("Punkte für die Auswahl: 0")
    }
    "reset the estimated points after keeping" in {
        val controller = new Controller(Game(dice = List(Dice(1), Dice(5), Dice(2)), activeDice = 3))
        controller.state = new KeepingState()
        val gui = new FarkleGUI(controller)

        gui.dicePanel.diceButtons(0).peer.doClick()
        gui.keepButton.peer.doClick()
        gui.estimateLabel.text should be("Punkte für die Auswahl: 0")
    }
    "close itself when the game is ended in the TUI" in {
        val controller = new Controller(Game())
        val gui = new FarkleGUI(controller)
        gui.visible = true
        controller.quit()
        gui.visible should be(false)
        controller.subscribers should not contain (gui)
    }
    "show the rules in a window when Hilfe is clicked" in {
        val controller = new Controller(Game())
        val gui = new FarkleGUI(controller)
        gui.helpFrame.visible should be(false)

        gui.helpButton.peer.doClick()
        gui.helpFrame.visible should be(true)
        gui.helpText.text should include("Eine 1: 100 Punkte")
        gui.helpText.text should include("Nach jedem Wurf muss mindestens ein Würfel behalten werden")

        gui.dispose()
        gui.helpFrame.visible should be(false)
    }
    "do nothing and show no error if keep is clicked without selection" in {
      val controller = new Controller(Game())
      val gui = new FarkleGUI(controller)
      
      // Wir klicken auf Keep, ohne vorher Würfel auszuwählen
      gui.keepButton.peer.doClick()
      
      // Es soll kein Error-Text erscheinen
      gui.infoLabel.text should be(" ")
    }
  }
}