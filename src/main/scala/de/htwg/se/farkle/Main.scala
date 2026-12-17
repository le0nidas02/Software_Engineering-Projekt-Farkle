package de.htwg.se.farkle

import de.htwg.se.farkle.model.gameComponent.gameBaseImpl.Game
import de.htwg.se.farkle.model.evaluatorComponent.evaluatorBaseImpl.KcdEvaluator
import de.htwg.se.farkle.controller.controllerComponent.{ControllerInterface, GameStatus}
import de.htwg.se.farkle.controller.controllerComponent.controllerBaseImpl.Controller
import de.htwg.se.farkle.util.Observer
import de.htwg.se.farkle.aview.TUI
import de.htwg.se.farkle.aview.gui.FarkleGUI
import scala.swing.Swing
import scala.util.Try
import java.awt.GraphicsEnvironment

// MVC Observer State Strategy Command
object Main {
  def main(args: Array[String]): Unit = {
    println("Starte Kingdom Come: Farkle...")
    
    // 1. Model und Controller erstellen
    val controller: ControllerInterface = new Controller(Game(), new KcdEvaluator())

    // Der erste Wurf des Spiels passiert automatisch, er ist der einzig mögliche Zug
    controller.rollDice()

    // 2. GUI sicher auf dem Swing-Thread starten
    // Ohne Display (oder wenn die GUI ausfällt) läuft die TUI allein weiter
    if (GraphicsEnvironment.isHeadless) {
      println("Kein Display gefunden – starte nur die TUI.")
    } else {
      Swing.onEDT {
        Try(new FarkleGUI(controller).visible = true).failed.foreach { e =>
          println(s"GUI konnte nicht gestartet werden (${e.getMessage}) – die TUI läuft weiter.")
        }
      }
    }
    
    // 3. TUI auf dem Main-Thread starten
    val tui = new TUI(controller)

    // Beenden in der GUI oder q in der TUI beendet das ganze Programm, auch während die TUI auf eine Eingabe wartet
    controller.add(new Observer {
      override def update(): Unit = if (controller.gameStatus == GameStatus.Quit) sys.exit(0)
    })
    tui.run()
  }
}