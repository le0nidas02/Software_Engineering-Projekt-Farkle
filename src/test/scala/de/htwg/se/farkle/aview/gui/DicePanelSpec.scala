package de.htwg.se.farkle.aview.gui

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import de.htwg.se.farkle.aview.ControllerMocks
import de.htwg.se.farkle.model.gameComponent.Dice
import de.htwg.se.farkle.model.gameComponent.gameBaseImpl.Game

class DicePanelSpec extends AnyWordSpec with ControllerMocks {
  "A DicePanel" should {
    "initialize with 6 hidden buttons" in {
      val panel = new DicePanel(mockController())
      panel.diceButtons.length should be(6)
    }
    "redraw correctly based on game dice and toggle selection" in {
      val panel = new DicePanel(mockController(game = Game(dice = List(Dice(1), Dice(5)))))
      panel.redraw()
      panel.diceButtons(0).visible should be(true)
      panel.diceButtons(0).text should be("1")
      
      // 1. Klick: Würfel auswählen
      panel.diceButtons(0).peer.doClick()
      panel.selectedIndices should contain(1)
      // Der Text bleibt gleich, aber das Set ändert sich!
      panel.diceButtons(0).text should be("1") 
      
      // 2. Klick: Würfel wieder abwählen
      panel.diceButtons(0).peer.doClick()
      panel.selectedIndices should not contain(1)
      panel.diceButtons(0).text should be("1")
    }
    "clear its selection cleanly" in {
      val panel = new DicePanel(mockController())
      panel.selectedIndices += 1
      panel.clearSelection()
      panel.selectedIndices should be(empty)
    }
  }
}
