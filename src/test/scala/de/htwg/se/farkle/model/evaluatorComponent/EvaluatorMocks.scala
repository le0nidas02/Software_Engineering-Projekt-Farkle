package de.htwg.se.farkle.model.evaluatorComponent

import org.scalamock.scalatest.MockFactory
import org.scalatest.TestSuite

trait EvaluatorMocks extends MockFactory { this: TestSuite =>
  def evaluatorScoring(points: Int): Evaluator = {
    val evaluator = mock[Evaluator]
    evaluator.evaluate.expects(*).returns(points).anyNumberOfTimes()
    (() => evaluator.rules).expects().returns(Nil).anyNumberOfTimes()
    evaluator
  }

  def evaluatorBustingFirstRoll(): Evaluator = {
    val evaluator = mock[Evaluator]
    inSequence {
      evaluator.evaluate.expects(*).returns(0).once()
      evaluator.evaluate.expects(*).returns(100).anyNumberOfTimes()
    }
    (() => evaluator.rules).expects().returns(Nil).anyNumberOfTimes()
    evaluator
  }
}
