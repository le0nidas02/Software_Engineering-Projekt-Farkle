package de.htwg.se.farkle.aview

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import de.htwg.se.farkle.controller.{Controller, KeepingState}
import de.htwg.se.farkle.model.{Game, Dice}
import java.io.{ByteArrayInputStream, ByteArrayOutputStream}

class TuiSpec extends AnyWordSpec {
  "A TUI" should {
    
    "process 'r' to roll dice and 'q' to quit" in {
      val controller = new Controller(Game())
      val tui = TUI(controller)
      val in = new ByteArrayInputStream("r\nq\n".getBytes)
      Console.withIn(in) { tui.run() }
      controller.game.dice.nonEmpty should be(true)
    }

    "process 'b' to bank the score" in {
      val controller = new Controller(Game())
      val tui = TUI(controller)
      
      // FIX: Wir geben dem Spieler 100 Punkte, damit das State Pattern das Sichern erlaubt!
      controller.game = controller.game.copy(turnScore = 100)
      
      val in = new ByteArrayInputStream("b\nq\n".getBytes)
      Console.withIn(in) { tui.run() }
      // Nach einem Bank-Befehl ist sofort Player 2 dran
      controller.game.currentPlayer.name should be("Player 2")
    }

    "process 'k 1 2' to keep dice" in {
      val controller = new Controller(Game())
      val tui = TUI(controller)
      
      // FIX: Damit 'keep' funktioniert, müssen wir im KeepingState sein und Würfel haben
      controller.state = new KeepingState()
      controller.game = controller.game.copy(dice = List(Dice(1), Dice(5), Dice(2)))
      
      val in = new ByteArrayInputStream("k 1 2\nq\n".getBytes)
      Console.withIn(in) { tui.run() }
      // Score sollte sich auf 150 aktualisieren
      controller.game.turnScore should be(150)
    }

    "handle invalid keep input like 'k a b' without crashing" in {
      val controller = new Controller(Game())
      val tui = TUI(controller)
      val in = new ByteArrayInputStream("k a b\nq\n".getBytes)
      Console.withIn(in) { tui.run() }
    }

    "handle completely unknown input correctly" in {
      val controller = new Controller(Game())
      val tui = TUI(controller)
      val in = new ByteArrayInputStream("blabla\nq\n".getBytes)
      Console.withIn(in) { tui.run() }
    }

    "process 'z' to undo" in {
  val controller = new Controller(Game())
  val tui = new TUI(controller)
  val in = new java.io.ByteArrayInputStream("z\nq\n".getBytes)
  Console.withIn(in) { tui.run() }
  // Da am Anfang kein Zustand zum Rückgängigmachen da ist, passiert nichts Schlimmes.
  controller.game.turnScore should be(0)
}

    "process 'y' to redo" in {
      val controller = new Controller(Game())
      val tui = new TUI(controller)
      val in = new java.io.ByteArrayInputStream("y\nq\n".getBytes)
      Console.withIn(in) { tui.run() }
      // Da am Anfang kein Zustand zum Wiederholen da ist, passiert nichts Schlimmes.
      controller.game.turnScore should be(0)
    }

    "print a welcome message and the board when started" in {
      val controller = new Controller(Game())
      val tui = new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) {
        Console.withIn(new ByteArrayInputStream("q\n".getBytes)) { tui.run() }
      }
      val text = out.toString
      text should include("Willkommen bei Kingdom Come: Farkle!")
      text should include("AKTUELLER SPIELER: Player 1")
      text should include("Keine Würfel auf dem Tisch")
      text should include("Gott befohlen, Heinrich!")
    }

    "print the rolled dice side by side on update" in {
      val controller = new Controller(Game(dice = List(Dice(1), Dice(6)), turnScore = 50))
      val tui = new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { tui.update() }
      val text = out.toString
      text should include("TURN SCORE:  50")
      text should include("[     ]  [* * *]")
      text should include("[  *  ]  [     ]")
      text should not include ("Keine Würfel auf dem Tisch")
    }

    "redraw itself when the controller changes, e.g. through the GUI" in {
      val controller = new Controller(Game(turnScore = 100))
      new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { controller.bank() }
      out.toString should include("AKTUELLER SPIELER: Player 2")
    }

    "exit the loop safely if input is null (EOF)" in {
      val controller = new Controller(Game())
      val tui = new TUI(controller)
      // Wir übergeben einen leeren Stream, was readLine dazu zwingt, "null" zurückzugeben
      val in = new java.io.ByteArrayInputStream(Array.emptyByteArray)
      Console.withIn(in) { tui.run() }
      // Wenn der Test hier ankommt und nicht in einer Endlosschleife hängt, ist der Zweig zu 100 % abgedeckt!
      controller.game.turnScore should be(0)
    }
  }
}