package de.htwg.se.farkle.controller.controllerComponent.controllerBaseImpl

import de.htwg.se.farkle.controller.controllerComponent.{ControllerInterface, GameStatus}
import de.htwg.se.farkle.model.gameComponent.{Dice, GameInterface}
import de.htwg.se.farkle.model.evaluatorComponent.Evaluator
import de.htwg.se.farkle.util.{Observable, UndoManager}

class Controller(initialGame: GameInterface, private[controllerBaseImpl] val evaluator: Evaluator)
    extends ControllerInterface with Observable {

  private var currentGame: GameInterface = initialGame
  override def game: GameInterface = currentGame
  private[controllerBaseImpl] def game_=(newGame: GameInterface): Unit = currentGame = newGame

  private[controllerBaseImpl] var state: GameState = new RollingState()
  private var status: GameStatus = GameStatus.Idle
  override def gameStatus: GameStatus = status
  private[controllerBaseImpl] val undoManager = new UndoManager()

  // Setzt den Status und lässt die Views ihn anzeigen, auch wenn eine Aktion nicht erlaubt war
  private[controllerBaseImpl] def report(newStatus: GameStatus): Unit = {
    status = newStatus
    notifyObservers()
  }

  // --- Delegation an das State Pattern ---
  override def rollDice(): Unit = state.rollDice(this)
  override def keep(indices: List[Int]): Unit = state.keep(this, indices)
  override def bank(): Unit = state.bank(this)

  // Regeln eines Zugs plus die Wertungsregeln der aktuellen Strategie (Hilfe in TUI und GUI)
  override def rules: List[String] = List(
    "Nach jedem Wurf muss mindestens ein Würfel behalten werden, der Punkte bringt.",
    "Danach mit den übrigen Würfeln weiterwürfeln oder die Punkte des Zuges sichern.",
    "Bringt ein Wurf keine Punkte (Bust), sind die Punkte des Zuges verloren und der nächste Spieler ist dran.",
    "Sind alle sechs Würfel gewertet (Hot Dice), darf mit allen sechs weitergewürfelt werden."
  ) ++ evaluator.rules

  // Beendet das Spiel für alle Views (Beenden in der GUI, q in der TUI)
  override def quit(): Unit = report(GameStatus.Quit)

  // --- Neue Undo/Redo Schnittstelle ---
  override def undo(): Unit = {
    undoManager.undoStep()
    report(GameStatus.Undone)
  }

  override def redo(): Unit = {
    undoManager.redoStep()
    report(GameStatus.Redone)
  }

// --- Hilfsmethoden für die Zustände (Command Pattern Integration) ---
  private[controllerBaseImpl] def doKeep(indices: List[Int]): Unit = {
    scoreSelection(indices) match {
      case Some((keptDice, points)) => applyKeep(keptDice, points)
      case None                     => report(GameStatus.InvalidKeep) // Der Controller ignoriert den illegalen Zug
    }
  }

  // Punkte, die die Auswahl bringen würde, 0 bei einer ungültigen Auswahl (für die Vorschau in der GUI)
  override def previewPoints(indices: List[Int]): Int = scoreSelection(indices).map(_._2).getOrElse(0)

  // Some((keptDice, points)) bei einer gültigen Auswahl, None wenn sie keine Punkte bringt oder einen nutzlosen Würfel enthält
  private[controllerBaseImpl] def scoreSelection(indices: List[Int]): Option[(List[Dice], Int)] = {
    val keptDice = indices.map(i => i - 1).flatMap(i => game.dice.lift(i))
    if (keptDice.isEmpty) None // nichts zu werten, der Evaluator muss nicht gefragt werden
    else {
      val points = evaluator.evaluate(keptDice)
      
      //Prüfen, ob "blinde Passagiere" (nutzlose Würfel) dabei sind.
      // Wenn das Entfernen eines Würfels den Score NICHT verändert, war er wertlos!
      val hasUselessDice = keptDice.exists { d =>
        evaluator.evaluate(keptDice.diff(List(d))) == points
      }
      
      if (points == 0 || hasUselessDice) None else Some((keptDice, points))
    }
  }

  private def applyKeep(keptDice: List[Dice], points: Int): Unit = {
    val newGame = game.keep(keptDice.length, points)
    undoManager.doStep(new SetCommand(this, game, state, newGame, new RollingState()))
    report(GameStatus.Kept(points))
  }

  private[controllerBaseImpl] def doBank(): Unit = {
    val banked = GameStatus.Banked(game.currentPlayer.name, game.turnScore)
    val (newGame, newState, newStatus) = startTurn(game.bankTurnScore().nextPlayer(), banked)

    undoManager.doStep(new SetCommand(this, game, state, newGame, newState))
    report(newStatus)
  }

  // Der nächste Spieler kann sowieso nur würfeln, deshalb passiert sein erster Wurf automatisch.
  // Ist auch dieser Wurf ein Bust, geht der Zug weiter und der darauffolgende Spieler würfelt von Hand.
  private[controllerBaseImpl] def startTurn(next: GameInterface, status: GameStatus): (GameInterface, GameState, GameStatus) = {
    val rolled = next.rollActive()
    if (evaluator.evaluate(rolled.dice) == 0) {
      val before = status match {
        case bust: GameStatus.Bust => Some(bust)
        case _                     => None
      }
      (rolled.nextPlayer(), new RollingState(), GameStatus.Bust(rolled.currentPlayer.name, rolled.dice, before))
    } else {
      (rolled, new KeepingState(), status)
    }
  }
}
