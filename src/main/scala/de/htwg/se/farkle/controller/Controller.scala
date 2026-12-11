package de.htwg.se.farkle.controller

import de.htwg.se.farkle.model.{Game, Dice, Evaluator, KcdEvaluator}
import de.htwg.se.farkle.util.{Observable, UndoManager}

class Controller(var game: Game, val evaluator: Evaluator = new KcdEvaluator()) extends Observable {
  
  var state: GameState = new RollingState()
  var gameStatus: GameStatus = GameStatus.Idle
  val undoManager = new UndoManager()

  // Sets the status and lets the views show it, also when an action was not allowed
  def report(status: GameStatus): Unit = {
    gameStatus = status
    notifyObservers()
  }

  // --- Delegation an das State Pattern ---
  def rollDice(): Unit = state.rollDice(this)
  def keep(indices: List[Int]): Unit = state.keep(this, indices)
  def bank(): Unit = state.bank(this)

  // Rules of a turn plus the scoring rules of the current strategy (help in TUI and GUI)
  def rules: List[String] = List(
    "Nach jedem Wurf muss mindestens ein Würfel behalten werden, der Punkte bringt.",
    "Danach mit den übrigen Würfeln weiterwürfeln oder die Punkte des Zuges sichern.",
    "Bringt ein Wurf keine Punkte (Bust), sind die Punkte des Zuges verloren und der nächste Spieler ist dran.",
    "Sind alle sechs Würfel gewertet (Hot Dice), darf mit allen sechs weitergewürfelt werden."
  ) ++ evaluator.rules

  // Ends the game for all views (Beenden in the GUI, q in the TUI)
  def quit(): Unit = report(GameStatus.Quit)

  // --- Neue Undo/Redo Schnittstelle ---
  def undo(): Unit = {
    undoManager.undoStep()
    report(GameStatus.Undone)
  }

  def redo(): Unit = {
    undoManager.redoStep()
    report(GameStatus.Redone)
  }

// --- Hilfsmethoden für die Zustände (Command Pattern Integration) ---
  def doKeep(indices: List[Int]): Unit = {
    scoreSelection(indices) match {
      case Some((keptDice, points)) => applyKeep(keptDice, points)
      case None                     => report(GameStatus.InvalidKeep) // Der Controller ignoriert den illegalen Zug
    }
  }

  // Points the selection would bring, 0 if it is not a legal selection (for the GUI preview)
  def previewPoints(indices: List[Int]): Int = scoreSelection(indices).map(_._2).getOrElse(0)

  // Some((keptDice, points)) for a legal selection, None if it brings no points or contains a useless die
  def scoreSelection(indices: List[Int]): Option[(List[Dice], Int)] = {
    val keptDice = indices.map(i => i - 1).flatMap(i => game.dice.lift(i))
    if (keptDice.isEmpty) None // nothing to score, no need to ask the evaluator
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
    var newActive = game.activeDice - keptDice.length
    if (newActive == 0) newActive = 6 
    
    val newGame = game.copy(
      turnScore = game.turnScore + points,
      activeDice = newActive,
      dice = List.empty 
    )
    val newState = new RollingState()
    
    undoManager.doStep(new SetCommand(this, game, state, newGame, newState))
    report(GameStatus.Kept(points))
  }

  def doBank(): Unit = {
    val currentPlayer = game.currentPlayer
    val updatedPlayer = currentPlayer.addScore(game.turnScore)
    val updatedPlayers = game.players.updated(game.currentPlayerIndex, updatedPlayer)
    
    val banked = GameStatus.Banked(currentPlayer.name, game.turnScore)
    val (newGame, newState, status) = startTurn(game.copy(players = updatedPlayers).nextPlayer(), banked)

    undoManager.doStep(new SetCommand(this, game, state, newGame, newState))
    report(status)
  }

  // The next player can only roll anyway, so their first roll happens automatically.
  // If that roll is a bust too, the turn passes on and the following player rolls by hand.
  def startTurn(next: Game, status: GameStatus): (Game, GameState, GameStatus) = {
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