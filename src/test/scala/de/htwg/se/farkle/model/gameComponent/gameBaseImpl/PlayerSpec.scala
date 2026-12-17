package de.htwg.se.farkle.model.gameComponent.gameBaseImpl

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._

class PlayerSpec extends AnyWordSpec {
  "A Player" should {
    "have a name and default score 0" in {
      val player = Player("Heinrich")
      player.name should be("Heinrich")
      player.score should be(0)
    }
    "be able to add score to his total returning a new Player object" in {
      val player = Player("Heinrich")
      val updatedPlayer = player.addScore(1000)
      updatedPlayer.score should be(1000)
      player.score should be(0) // Der alte Spieler bleibt unverändert (Immutable!)
    }
    "use fair dice by default" in {
      Player("Heinrich").dice should be(FairDice)
    }
    "keep his own dice when adding score" in {
      val loaded = LoadedDice.lucky()
      Player("Heinrich", dice = loaded).addScore(500).dice should be theSameInstanceAs loaded
    }
  }
}