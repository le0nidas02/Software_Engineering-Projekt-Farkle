package de.htwg.se.farkle.aview

import de.htwg.se.farkle.controller.{Controller, GameStatus}
import de.htwg.se.farkle.model.{Dice, Field}
import de.htwg.se.farkle.util.Observer
import scala.util.{Try, Success, Failure}
import scala.io.StdIn.readLine

class TUI(controller: Controller) extends Observer {
  controller.add(this)

  def run(): Unit = {
    println("Willkommen bei Kingdom Come: Farkle!")
    println("Befehle: r = würfeln, k 1 2 = Würfel 1 und 2 behalten, b = Punkte sichern, z = rückgängig, y = wiederholen, h = Hilfe, q = beenden")
    update()

    var continue = true
    while (continue) {
      // Option instead of null: readLine returns null on EOF (Task 8)
      continue = Option(readLine("Befehl: ")) match {
        case Some(input) => processInputLine(input)
        case None        => false
      }
    }
  }

  def processInputLine(input: String): Boolean = {
    input.trim.toLowerCase match {
      case "q" =>
        // Ends the whole game like Beenden in the GUI; the goodbye comes from update()
        controller.quit()
        false
      case "r" => 
        controller.rollDice()
        true
      case "b" => 
        controller.bank()
        true
      case "z" =>
        controller.undo()
        true
      case "y" =>
        controller.redo()
        true
      case "h" =>
        println("Regeln:")
        controller.rules.foreach(rule => println(s"- $rule"))
        true
      case cmd if cmd.startsWith("k ") =>
        val args = cmd.stripPrefix("k ").trim.split(" ").toList
        
        // Try Monade: (Task 8 erfüllt!)
        val tryIndices = Try(args.map(_.toInt))
        tryIndices match {
          case Success(indices) => controller.keep(indices)
          case Failure(_) => println("Ungültige Eingabe. Bitte zum Beispiel k 1 2 eingeben.")
        }
        true
      case _ =>
        println("Unbekannter Befehl. Möglich sind r, k 1 2, b, z, y, h und q.")
        true
    }
  }

  override def update(): Unit = controller.gameStatus match {
    case GameStatus.Quit => println(s"${GameStatus.Quit.message} Gott befohlen, Heinrich!")
    case _               => printBoard()
  }

  private def printBoard(): Unit = {
    val game = controller.game
    println("\n" + "=" * 50)
    println(s"Am Zug: ${game.currentPlayer.name}")
    println(s"Gesamtpunkte: ${game.players.map(p => s"${p.name}: ${p.score}").mkString(" | ")}")
    println(s"Punkte in diesem Zug: ${game.turnScore} | Würfel übrig: ${game.activeDice}")
    println("-" * 50)

    controller.gameStatus match {
      case bust: GameStatus.Bust => printBust(bust)
      case _                     =>
    }
    if (game.dice.nonEmpty) println(diceToString(game.dice))
    else println("Keine Würfel auf dem Tisch.")
    println("-" * 50)
    println(controller.gameStatus.message)
    println("=" * 50)
  }

  // Earlier busts first, so the rolls appear in the order they happened
  private def printBust(bust: GameStatus.Bust): Unit = {
    bust.before.foreach(printBust)
    println(s"Wurf von ${bust.player}: Bust")
    println(diceToString(bust.dice))
    println("-" * 50)
  }

  // Numbers above the dice, so the player knows what to type after k
  def diceToString(dice: List[Dice]): String = {
    val numbers = dice.indices.map(i => s"   ${i + 1}   ").mkString("  ")
    val values = dice.map(_.value).mkString(", ")
    s"$numbers\n${Field(dice)}\nGewürfelt: $values"
  }
}
