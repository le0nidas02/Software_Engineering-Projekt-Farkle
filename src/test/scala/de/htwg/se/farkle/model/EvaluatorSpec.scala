package de.htwg.se.farkle.model

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._

class EvaluatorSpec extends AnyWordSpec {
  "A KcdEvaluator" should {
    val evaluator = new KcdEvaluator()

    "score single 1s as 100 and 5s as 50" in {
      evaluator.evaluate(List(Dice(1))) should be(100)
      evaluator.evaluate(List(Dice(5))) should be(50)
      evaluator.evaluate(List(Dice(1), Dice(5))) should be(150)
    }

    "return 0 for dice that do not score" in {
      evaluator.evaluate(List(Dice(2), Dice(3), Dice(4), Dice(6))) should be(0)
    }

    "score triplets correctly (KCD rules)" in {
      evaluator.evaluate(List.fill(3)(Dice(1))) should be(1000)
      evaluator.evaluate(List.fill(3)(Dice(2))) should be(200)
      evaluator.evaluate(List.fill(3)(Dice(5))) should be(500)
    }

    "score four, five and six of a kind by doubling the score" in {
      evaluator.evaluate(List.fill(4)(Dice(2))) should be(400)
      evaluator.evaluate(List.fill(5)(Dice(1))) should be(4000)
      evaluator.evaluate(List.fill(6)(Dice(1))) should be(8000)
    }
    
    "score KCD straights correctly regardless of input order" in {
      evaluator.evaluate(List(1, 2, 3, 4, 5, 6).map(Dice(_))) should be(1500)
      evaluator.evaluate(List(1, 2, 3, 4, 5).map(Dice(_))) should be(500)
      evaluator.evaluate(List(2, 3, 4, 5, 6).map(Dice(_))) should be(750)
    }
    
    "score mixed combinations correctly" in {
      evaluator.evaluate(List(Dice(2), Dice(2), Dice(2), Dice(5))) should be(250)
    }

    "describe its rules for the help" in {
      evaluator.rules should be(List(
        "Eine 1: 100 Punkte",
        "Eine 5: 50 Punkte",
        "Drei gleiche: Augenzahl mal 100, zum Beispiel drei 4er: 400 Punkte",
        "Drei 1er: 1000 Punkte",
        "Jeder weitere gleiche Würfel verdoppelt: vier 4er: 800, fünf 4er: 1600, sechs 4er: 3200 Punkte",
        "Straße 1 bis 5: 500 Punkte",
        "Straße 2 bis 6: 750 Punkte",
        "Straße 1 bis 6: 1500 Punkte",
        "2, 3, 4 und 6 bringen einzeln keine Punkte"
      ))
    }

    "score exactly the examples named in its rules" in {
      def score(values: Int*) = evaluator.evaluate(values.toList.map(Dice(_)))
      score(1) should be(100)
      score(5) should be(50)
      score(4, 4, 4) should be(400)
      score(1, 1, 1) should be(1000)
      score(4, 4, 4, 4) should be(800)
      score(4, 4, 4, 4, 4) should be(1600)
      score(4, 4, 4, 4, 4, 4) should be(3200)
      score(1, 2, 3, 4, 5) should be(500)
      score(2, 3, 4, 5, 6) should be(750)
      score(1, 2, 3, 4, 5, 6) should be(1500)
      List(2, 3, 4, 6).map(score(_)) should be(List(0, 0, 0, 0))
    }
  }

  "An Evaluator without own rules" should {
    "describe no rules" in {
      val evaluator = new Evaluator { override def evaluate(dice: List[Dice]): Int = 0 }
      evaluator.rules should be(empty)
    }
  }
}