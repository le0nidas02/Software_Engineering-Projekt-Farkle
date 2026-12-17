package de.htwg.se.farkle.controller.controllerComponent.controllerBaseImpl

import de.htwg.se.farkle.util.Command
import de.htwg.se.farkle.model.gameComponent.GameInterface

private[controllerBaseImpl] class SetCommand(controller: Controller, oldGame: GameInterface, oldState: GameState, newGame: GameInterface, newState: GameState) extends Command {
  override def doStep(): Unit = {
    controller.game = newGame
    controller.state = newState
  }
  
  override def undoStep(): Unit = {
    controller.game = oldGame
    controller.state = oldState
  }
  
  override def redoStep(): Unit = {
    controller.game = newGame
    controller.state = newState
  }
}