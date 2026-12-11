package de.htwg.se.farkle.aview

import de.htwg.se.farkle.controller.Controller
import de.htwg.se.farkle.util.Observer
import scala.util.{Try, Success, Failure}
import scala.io.StdIn.readLine

class TUI(controller: Controller) extends Observer {
  controller.add(this)

  def run(): Unit = {
    println("Willkommen bei Kingdom Come: Farkle!")
    println("Befehle: 'r' = roll, 'k 1 2' = behalte Würfel 1 & 2, 'b' = bank (Punkte sichern), 'z' = undo, 'y' = redo, 'q' = quit")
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
        println("Gott befohlen, Heinrich!")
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
      case cmd if cmd.startsWith("k ") =>
        val args = cmd.stripPrefix("k ").trim.split(" ").toList
        
        // Try Monade: (Task 8 erfüllt!)
        val tryIndices = Try(args.map(_.toInt))
        tryIndices match {
          case Success(indices) => controller.keep(indices)
          case Failure(_) => println("Ungültige Eingabe! Bitte z.B. 'k 1 2' verwenden.")
        }
        true
      case _ =>
        println("Unbekannter Befehl! Nutze: 'r', 'k 1 2', 'b', 'z', 'y' oder 'q'")
        true
    }
  }

  override def update(): Unit = {
    val game = controller.game
    println("\n" + "=" * 50)
    println(s"👑 AKTUELLER SPIELER: ${game.currentPlayer.name}")
    println(s"💰 TOTAL SCORE: ${game.players(0).name} [${game.players(0).score}] vs ${game.players(1).name} [${game.players(1).score}]")
    println(s"🔥 TURN SCORE:  ${game.turnScore}   |   🎲 VERFÜGBAR: ${game.activeDice}")
    println("-" * 50)

    if (game.dice.nonEmpty) {
      val lines = game.dice.map(_.toString.split("\n"))
      for (i <- 0 until 3) {
        println(lines.map(_(i)).mkString("  "))
      }
    } else {
      println("Keine Würfel auf dem Tisch. Drücke 'r' zum Würfeln.")
    }
    println("=" * 50)
  }
}