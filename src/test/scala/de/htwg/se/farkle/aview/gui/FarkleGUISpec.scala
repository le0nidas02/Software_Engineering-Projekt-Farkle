package de.htwg.se.farkle.aview.gui

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import de.htwg.se.farkle.aview.ControllerMocks
import de.htwg.se.farkle.controller.controllerComponent.GameStatus
import de.htwg.se.farkle.controller.controllerComponent.controllerBaseImpl.Controller
import de.htwg.se.farkle.model.gameComponent.Dice
import de.htwg.se.farkle.model.gameComponent.gameBaseImpl.Game
import de.htwg.se.farkle.model.evaluatorComponent.EvaluatorMocks
import de.htwg.se.farkle.model.evaluatorComponent.evaluatorBaseImpl.KcdEvaluator

class FarkleGUISpec extends AnyWordSpec with ControllerMocks with EvaluatorMocks {
  "A FarkleGUI" should {

    "forward a click on Würfeln to the controller" in {
      val controller = mockController()
      (() => controller.rollDice()).expects().once()
      new FarkleGUI(controller).rollButton.peer.doClick()
    }

    "forward all selected dice to keep on a click on Auswahl behalten" in {
      val controller = mockController(game = Game(dice = List(Dice(1), Dice(5), Dice(2))))
      controller.keep.expects(List(1, 2)).once()
      val gui = new FarkleGUI(controller)
      gui.dicePanel.selectedIndices += 2
      gui.dicePanel.selectedIndices += 1
      gui.keepButton.peer.doClick()
    }

    "forward keep without a selection, the controller decides that nothing happens" in {
      val controller = mockController()
      controller.keep.expects(Nil).once()
      val gui = new FarkleGUI(controller)
      gui.keepButton.peer.doClick()
      gui.infoLabel.text should be(" ")
    }

    "forward a click on Bank to the controller" in {
      val controller = mockController()
      (() => controller.bank()).expects().once()
      new FarkleGUI(controller).bankButton.peer.doClick()
    }

    "forward undo and redo from the menu" in {
      val controller = mockController()
      inSequence {
        (() => controller.undo()).expects().once()
        (() => controller.redo()).expects().once()
      }
      val gui = new FarkleGUI(controller)
      gui.undoAction.apply()
      gui.redoAction.apply()
    }

    "show the error of an invalid keep" in {
      val gui = new FarkleGUI(mockController(status = GameStatus.InvalidKeep))
      gui.infoLabel.text should include("Ungültig")
    }

    "show hot dice when all six dice are available again after keeping" in {
      val gui = new FarkleGUI(mockController(game = Game(turnScore = 100, activeDice = 6), status = GameStatus.Kept(100)))
      gui.infoLabel.text should include("HOT DICE")
    }

    "not show hot dice when dice are left after keeping" in {
      val gui = new FarkleGUI(mockController(game = Game(turnScore = 100, activeDice = 2), status = GameStatus.Kept(100)))
      gui.infoLabel.text should not include ("HOT DICE")
    }

    "show the points the controller previews for the selected dice" in {
      val preview: List[Int] => Int = {
        case List(1)    => 100
        case List(1, 2) => 150
        case _          => 0
      }
      val gui = new FarkleGUI(mockController(game = Game(dice = List(Dice(1), Dice(5), Dice(2))), preview = preview))
      gui.estimateLabel.text should be("Punkte für die Auswahl: 0")

      gui.dicePanel.diceButtons(0).peer.doClick()
      gui.estimateLabel.text should be("Punkte für die Auswahl: 100")
      gui.dicePanel.diceButtons(1).peer.doClick()
      gui.estimateLabel.text should be("Punkte für die Auswahl: 150")
      gui.dicePanel.diceButtons(2).peer.doClick()
      gui.estimateLabel.text should be("Punkte für die Auswahl: 0")
    }

    "clear the selection and the preview when the controller reports a change" in {
      val gui = new FarkleGUI(mockController(game = Game(dice = List(Dice(1), Dice(5))), preview = _.length * 100))
      gui.dicePanel.diceButtons(0).peer.doClick()
      gui.estimateLabel.text should be("Punkte für die Auswahl: 100")

      gui.update()
      gui.dicePanel.selectedIndices should be(empty)
      gui.estimateLabel.text should be("Punkte für die Auswahl: 0")
    }

    "show the rules in a window when Hilfe is clicked" in {
      val gui = new FarkleGUI(mockController())
      gui.helpFrame.visible should be(false)

      gui.helpButton.peer.doClick()
      gui.helpFrame.visible should be(true)
      gui.helpText.text should include("Eine 1: 100 Punkte")

      gui.dispose()
      gui.helpFrame.visible should be(false)
    }

    "update labels correctly" in {
      val gui = new FarkleGUI(new Controller(Game(), new KcdEvaluator()))
      gui.update()
      gui.turnLabel.text should include("Player 1")
    }

    "trigger exit via menu action without crashing" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      val gui = new FarkleGUI(controller)
      gui.exitAction.apply()
      gui.visible should be(false)
      // Beenden beendet das ganze Spiel, nicht nur das Fenster
      controller.gameStatus should be(GameStatus.Quit)
      controller.subscribers should not contain (gui)
    }

    "only close itself and stop observing the controller when the window is closed" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      val gui = new FarkleGUI(controller)
      gui.visible = true
      gui.closeOperation()
      gui.visible should be(false)
      // Das X des Fensters schließt nur die GUI, das Spiel geht in der TUI weiter
      controller.gameStatus should not be (GameStatus.Quit)
      controller.subscribers should not contain (gui)
    }

    "show a bust with the rolled dice" in {
      val controller = new Controller(Game(), evaluatorBustingFirstRoll())
      val gui = new FarkleGUI(controller)

      controller.rollDice()
      val bust = controller.gameStatus.asInstanceOf[GameStatus.Bust]
      gui.infoLabel.text should include("Bust bei Player 1")
      gui.infoLabel.text should include("gewürfelt: " + bust.dice.map(_.value).mkString(", "))
      gui.turnLabel.text should include("Player 2")
    }

    "show both busts if the automatic roll is a bust too" in {
      val controller = new Controller(Game(), evaluatorScoring(0))
      val gui = new FarkleGUI(controller)

      controller.rollDice()
      gui.infoLabel.text should include("Bust bei Player 1")
      gui.infoLabel.text should include("Bust bei Player 2")
    }

    "close itself when the game is ended in the TUI" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      val gui = new FarkleGUI(controller)
      gui.visible = true
      controller.quit()
      gui.visible should be(false)
      controller.subscribers should not contain (gui)
    }

    "show the rules of the real controller, including the rules of a turn" in {
      val gui = new FarkleGUI(new Controller(Game(), new KcdEvaluator()))
      gui.helpText.text should include("Nach jedem Wurf muss mindestens ein Würfel behalten werden")
      gui.dispose()
    }
  }
}
