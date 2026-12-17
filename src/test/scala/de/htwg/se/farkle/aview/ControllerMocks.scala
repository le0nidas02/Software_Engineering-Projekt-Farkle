package de.htwg.se.farkle.aview

import org.scalamock.scalatest.MockFactory
import org.scalatest.TestSuite
import de.htwg.se.farkle.controller.controllerComponent.{ControllerInterface, GameStatus}
import de.htwg.se.farkle.model.gameComponent.GameInterface
import de.htwg.se.farkle.model.gameComponent.gameBaseImpl.Game

trait ControllerMocks extends MockFactory { this: TestSuite =>
  def mockController(
    game: GameInterface = Game(),
    status: GameStatus = GameStatus.Idle,
    preview: List[Int] => Int = _ => 0
  ): ControllerInterface = {
    val controller = mock[ControllerInterface]
    controller.add.expects(*).anyNumberOfTimes()
    controller.remove.expects(*).anyNumberOfTimes()
    (() => controller.game).expects().returns(game).anyNumberOfTimes()
    (() => controller.gameStatus).expects().returns(status).anyNumberOfTimes()
    (() => controller.rules).expects().returns(List("Eine 1: 100 Punkte")).anyNumberOfTimes()
    controller.previewPoints.expects(*).onCall(preview).anyNumberOfTimes()
    controller
  }
}
