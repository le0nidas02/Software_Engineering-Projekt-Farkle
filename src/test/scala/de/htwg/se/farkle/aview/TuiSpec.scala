package de.htwg.se.farkle.aview

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import de.htwg.se.farkle.controller.{Controller, KeepingState, GameStatus}
import de.htwg.se.farkle.model.{Game, Dice, Evaluator}
import java.io.{ByteArrayInputStream, ByteArrayOutputStream}

class TuiSpec extends AnyWordSpec {
  val scoringEvaluator = new Evaluator { override def evaluate(dice: List[Dice]): Int = 100 }

  "A TUI" should {
    
    "process 'r' to roll dice and 'q' to quit" in {
      val controller = new Controller(Game())
      val tui = TUI(controller)
      val in = new ByteArrayInputStream("r\nq\n".getBytes)
      Console.withIn(in) { tui.run() }
      controller.game.dice.nonEmpty should be(true)
    }

    "process 'b' to bank the score" in {
      val controller = new Controller(Game(), scoringEvaluator)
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
      text should include("Befehle: r = würfeln, k 1 2 = Würfel 1 und 2 behalten, b = Punkte sichern, z = rückgängig, y = wiederholen, h = Hilfe, q = beenden")
      text should include("Am Zug: Player 1")
      text should include("Gesamtpunkte: Player 1: 0 | Player 2: 0")
      text should include("Keine Würfel auf dem Tisch.")
      text should include("Mit r würfeln.")
      text should include("Gott befohlen, Heinrich!")
    }

    "use plain text without emojis or words in capital letters" in {
      val controller = new Controller(Game(dice = List(Dice(1))))
      val tui = new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { tui.update() }
      val text = out.toString
      text.exists(Character.isSurrogate) should be(false)
      text should not include ("SPIELER")
      text should not include ("SCORE")
    }

    "print the rolled dice side by side on update" in {
      val controller = new Controller(Game(dice = List(Dice(1), Dice(6)), turnScore = 50))
      val tui = new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { tui.update() }
      val text = out.toString
      text should include("Punkte in diesem Zug: 50 | Würfel übrig: 6")
      text should include("   1        2   ")
      text should include("[     ]  [* * *]")
      text should include("[  *  ]  [     ]")
      text should include("Gewürfelt: 1, 6")
      text should not include ("Keine Würfel auf dem Tisch")
    }

    "show the dice of a bust and the automatic roll of the next player" in {
      val firstRollBust = new Evaluator {
        var calls = 0
        override def evaluate(dice: List[Dice]): Int = { calls += 1; if (calls == 1) 0 else 100 }
      }
      val controller = new Controller(Game(), firstRollBust)
      new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { controller.rollDice() }
      val text = out.toString
      text should include("Wurf von Player 1: Bust")
      text should include("Bust bei Player 1:")
      text should include("Am Zug: Player 2")
      "Gewürfelt: ".r.findAllIn(text).length should be(2)
    }

    "show both rolls if two busts happen in a row" in {
      val zeroEvaluator = new Evaluator { override def evaluate(dice: List[Dice]): Int = 0 }
      val controller = new Controller(Game(), zeroEvaluator)
      new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { controller.rollDice() }
      val text = out.toString
      text should include("Wurf von Player 1: Bust")
      text should include("Wurf von Player 2: Bust")
      text should include("Keine Würfel auf dem Tisch.")
    }

    "tell the player why a command had no effect" in {
      val controller = new Controller(Game(dice = List(Dice(2), Dice(3))))
      controller.state = new KeepingState()
      val tui = new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) {
        tui.processInputLine("k 9")
        tui.processInputLine("b")
      }
      val text = out.toString
      text should include("Ungültige Auswahl.")
      text should include("Erst Würfel mit k behalten.")
    }

    "redraw itself when the controller changes, e.g. through the GUI" in {
      val controller = new Controller(Game(turnScore = 100), scoringEvaluator)
      new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { controller.bank() }
      out.toString should include("Am Zug: Player 2")
      out.toString should include("Player 1 sichert 100 Punkte.")
    }

    "say goodbye instead of drawing the board when the game is ended in the GUI" in {
      val controller = new Controller(Game())
      new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { controller.quit() }
      out.toString should include("Das Spiel wurde beendet. Gott befohlen, Heinrich!")
      out.toString should not include ("Am Zug")
    }

    "show the rules on 'h'" in {
      val controller = new Controller(Game())
      val tui = new TUI(controller)
      val out = new ByteArrayOutputStream()
      val continue = Console.withOut(out) { tui.processInputLine("h") }
      continue should be(true)
      val text = out.toString
      text should include("Regeln:")
      text should include("- Eine 1: 100 Punkte")
      text should include("- Straße 1 bis 6: 1500 Punkte")
      text should include("- Nach jedem Wurf muss mindestens ein Würfel behalten werden")
    }

    "list 'h' among the commands for unknown input" in {
      val tui = new TUI(new Controller(Game()))
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { tui.processInputLine("blabla") }
      out.toString should include("Möglich sind r, k 1 2, b, z, y, h und q.")
    }

    "end the whole game on 'q', like Beenden in the GUI" in {
      val controller = new Controller(Game())
      val tui = new TUI(controller)
      val out = new ByteArrayOutputStream()
      val continue = Console.withOut(out) { tui.processInputLine("q") }
      continue should be(false)
      controller.gameStatus should be(GameStatus.Quit)
      "Gott befohlen, Heinrich!".r.findAllIn(out.toString).length should be(1)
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