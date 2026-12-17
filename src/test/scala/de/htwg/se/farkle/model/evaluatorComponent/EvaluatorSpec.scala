package de.htwg.se.farkle.model.evaluatorComponent

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import de.htwg.se.farkle.model.gameComponent.Dice

class EvaluatorSpec extends AnyWordSpec {
  "An Evaluator without own rules" should {
    "describe no rules" in {
      val evaluator = new Evaluator { override def evaluate(dice: List[Dice]): Int = 0 }
      evaluator.rules should be(empty)
    }
  }
}
