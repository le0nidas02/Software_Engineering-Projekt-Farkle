package de.htwg.se.farkle.controller

trait GameState {
  def rollDice(controller: Controller): Unit
  def keep(controller: Controller, indices: List[Int]): Unit
  def bank(controller: Controller): Unit
}

class RollingState extends GameState {
  override def rollDice(controller: Controller): Unit = {
    val oldGame = controller.game
    val oldState = controller.state
    
    val rolled = controller.game.rollActive()
    var newGame = rolled
    var newState: GameState = new KeepingState()
    var status: GameStatus = GameStatus.Rolled
    
    // Bust-Check: the rolled dice go into the status, so the player still sees them
    if (rolled.dice.nonEmpty && controller.evaluator.evaluate(rolled.dice) == 0) {
      newGame = rolled.nextPlayer()
      newState = new RollingState()
      status = GameStatus.Bust(rolled.dice)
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

class KeepingState extends GameState {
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