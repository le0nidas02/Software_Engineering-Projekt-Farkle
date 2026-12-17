package de.htwg.se.farkle.aview

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import de.htwg.se.farkle.controller.controllerComponent.GameStatus
import de.htwg.se.farkle.controller.controllerComponent.controllerBaseImpl.Controller
import de.htwg.se.farkle.model.gameComponent.Dice
import de.htwg.se.farkle.model.gameComponent.gameBaseImpl.Game
import de.htwg.se.farkle.model.evaluatorComponent.EvaluatorMocks
import de.htwg.se.farkle.model.evaluatorComponent.evaluatorBaseImpl.KcdEvaluator
import java.io.{ByteArrayInputStream, ByteArrayOutputStream}

class TuiSpec extends AnyWordSpec with ControllerMocks with EvaluatorMocks {

  def run(tui: TUI, input: String): String = {
    val out = new ByteArrayOutputStream()
    Console.withOut(out) { Console.withIn(new ByteArrayInputStream(input.getBytes)) { tui.run() } }
    out.toString
  }

  "A TUI" should {
    
    "forward 'r' to the controller and end the game on 'q'" in {
      val controller = mockController()
      (() => controller.rollDice()).expects().once()
      (() => controller.quit()).expects().once()
      run(TUI(controller), "r\nq\n")
    }

    "forward 'b' to the controller" in {
      val controller = mockController()
      (() => controller.bank()).expects().once()
      (() => controller.quit()).expects().once()
      run(TUI(controller), "b\nq\n")
    }

    "forward 'k 1 2' as the list of dice to keep" in {
      val controller = mockController()
      controller.keep.expects(List(1, 2)).once()
      (() => controller.quit()).expects().once()
      run(TUI(controller), "k 1 2\nq\n")
    }

    "not call the controller for invalid keep input like 'k a b'" in {
      val controller = mockController()
      controller.keep.expects(*).never()
      (() => controller.quit()).expects().once()
      run(TUI(controller), "k a b\nq\n") should include("Ungültige Eingabe.")
    }

    "not call the controller for unknown input" in {
      val controller = mockController()
      (() => controller.quit()).expects().once()
      run(TUI(controller), "blabla\nq\n") should include("Unbekannter Befehl.")
    }

    "forward 'z' to undo and 'y' to redo" in {
      val controller = mockController()
      inSequence {
        (() => controller.undo()).expects().once()
        (() => controller.redo()).expects().once()
        (() => controller.quit()).expects().once()
      }
      run(TUI(controller), "z\ny\nq\n")
    }

    "show the message of the controller's status" in {
      val invalid = new ByteArrayOutputStream()
      Console.withOut(invalid) { TUI(mockController(status = GameStatus.InvalidKeep)).update() }
      invalid.toString should include("Ungültige Auswahl.")

      val keepFirst = new ByteArrayOutputStream()
      Console.withOut(keepFirst) { TUI(mockController(status = GameStatus.KeepFirst)).update() }
      keepFirst.toString should include("Erst Würfel mit k behalten.")
    }

    "print a welcome message and the board when started" in {
      val controller = new Controller(Game(), new KcdEvaluator())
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
      val controller = new Controller(Game(dice = List(Dice(1))), new KcdEvaluator())
      val tui = new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { tui.update() }
      val text = out.toString
      text.exists(Character.isSurrogate) should be(false)
      text should not include ("SPIELER")
      text should not include ("SCORE")
    }

    "print the rolled dice side by side on update" in {
      val controller = new Controller(Game(dice = List(Dice(1), Dice(6)), turnScore = 50), new KcdEvaluator())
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
      val controller = new Controller(Game(), evaluatorBustingFirstRoll())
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
      val controller = new Controller(Game(), evaluatorScoring(0))
      new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { controller.rollDice() }
      val text = out.toString
      text should include("Wurf von Player 1: Bust")
      text should include("Wurf von Player 2: Bust")
      text should include("Keine Würfel auf dem Tisch.")
    }

    "redraw itself when the controller changes, e.g. through the GUI" in {
      val controller = new Controller(Game(turnScore = 100), evaluatorScoring(100))
      new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { controller.bank() }
      out.toString should include("Am Zug: Player 2")
      out.toString should include("Player 1 sichert 100 Punkte.")
    }

    "say goodbye instead of drawing the board when the game is ended in the GUI" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      new TUI(controller)
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { controller.quit() }
      out.toString should include("Das Spiel wurde beendet. Gott befohlen, Heinrich!")
      out.toString should not include ("Am Zug")
    }

    "show the rules on 'h'" in {
      val controller = new Controller(Game(), new KcdEvaluator())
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
      val tui = new TUI(new Controller(Game(), new KcdEvaluator()))
      val out = new ByteArrayOutputStream()
      Console.withOut(out) { tui.processInputLine("blabla") }
      out.toString should include("Möglich sind r, k 1 2, b, z, y, h und q.")
    }

    "end the whole game on 'q', like Beenden in the GUI" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      val tui = new TUI(controller)
      val out = new ByteArrayOutputStream()
      val continue = Console.withOut(out) { tui.processInputLine("q") }
      continue should be(false)
      controller.gameStatus should be(GameStatus.Quit)
      "Gott befohlen, Heinrich!".r.findAllIn(out.toString).length should be(1)
    }

    "exit the loop safely if input is null (EOF)" in {
      val controller = new Controller(Game(), new KcdEvaluator())
      val tui = new TUI(controller)
      // Wir übergeben einen leeren Stream, was readLine dazu zwingt, "null" zurückzugeben
      val in = new java.io.ByteArrayInputStream(Array.emptyByteArray)
      Console.withIn(in) { tui.run() }
      // Wenn der Test hier ankommt und nicht in einer Endlosschleife hängt, ist der Zweig zu 100 % abgedeckt!
      controller.game.turnScore should be(0)
    }
  }
}