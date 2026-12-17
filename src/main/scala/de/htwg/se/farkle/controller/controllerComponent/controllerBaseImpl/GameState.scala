package de.htwg.se.farkle.controller.controllerComponent.controllerBaseImpl

import de.htwg.se.farkle.controller.controllerComponent.GameStatus

private[controllerBaseImpl] trait GameState {
  def rollDice(controller: Controller): Unit
  def keep(controller: Controller, indices: List[Int]): Unit
  def bank(controller: Controller): Unit
}

private[controllerBaseImpl] class RollingState extends GameState {
  override def rollDice(controller: Controller): Unit = {
    val oldGame = controller.game
    val oldState = controller.state
    
    val rolled = controller.game.rollActive()
    
    // Bust-Check: Die gewürfelten Würfel kommen in den Status, damit der Spieler sie noch sieht.
    // Danach passiert der erste Wurf des nächsten Spielers automatisch.
    val (newGame, newState, status) =
      if (rolled.dice.nonEmpty && controller.evaluator.evaluate(rolled.dice) == 0) {
        val bust = GameStatus.Bust(rolled.currentPlayer.name, rolled.dice)
        controller.startTurn(rolled.nextPlayer(), bust)
      } else {
        (rolled, new KeepingState(), GameStatus.Rolled)
      }
    
    // Änderung über das Command Pattern ausführen!
    controller.undoManager.doStep(new SetCommand(controller, oldGame, oldState, newGame, newState))
    controller.report(status)
  }

  override def keep(controller: Controller, indices: List[Int]): Unit = {
    // Nicht erlaubt im RollingState
    controller.report(GameStatus.RollFirst)
  }

  override def bank(controller: Controller): Unit = {
    if (controller.game.turnScore > 0) {
      controller.doBank()
    } else {
      controller.report(GameStatus.NothingToBank)
    }
  }
}

private[controllerBaseImpl] class KeepingState extends GameState {
  override def rollDice(controller: Controller): Unit = {
    // Nicht erlaubt, er muss erst Würfel behalten
    controller.report(GameStatus.KeepFirst)
  }

  override def keep(controller: Controller, indices: List[Int]): Unit = {
    controller.doKeep(indices)
  }

  override def bank(controller: Controller): Unit = {
    // Nicht erlaubt, er muss die liegenden Würfel erst auswerten
    controller.report(GameStatus.KeepFirst)
  }
}