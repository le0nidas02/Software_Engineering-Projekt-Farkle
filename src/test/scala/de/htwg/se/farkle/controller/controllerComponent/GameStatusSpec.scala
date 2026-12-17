package de.htwg.se.farkle.controller.controllerComponent

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers._
import de.htwg.se.farkle.model.gameComponent.Dice

class GameStatusSpec extends AnyWordSpec {
  "A GameStatus" should {
    "give the player a plain German hint for every status" in {
      GameStatus.Idle.message should be("Mit r würfeln.")
      GameStatus.Rolled.message should be("Wähle Würfel mit Punkten, zum Beispiel k 1 2.")
      GameStatus.Kept(150).message should be("150 Punkte behalten. Mit r weiterwürfeln oder mit b sichern.")
      GameStatus.Banked("Player 1", 300).message should be("Player 1 sichert 300 Punkte. Für den nächsten Spieler wurde schon gewürfelt.")
      GameStatus.Bust("Player 1", List(Dice(2), Dice(3))).message should be("Bust bei Player 1: Der Wurf bringt keine Punkte, die Punkte des Zuges sind verloren.")
      GameStatus.InvalidKeep.message should be("Ungültige Auswahl. Es dürfen nur Würfel behalten werden, die Punkte bringen.")
      GameStatus.RollFirst.message should be("Erst mit r würfeln.")
      GameStatus.KeepFirst.message should be("Erst Würfel mit k behalten.")
      GameStatus.NothingToBank.message should be("Noch keine Punkte zum Sichern. Erst würfeln und Würfel behalten.")
      GameStatus.Undone.message should be("Letzter Schritt rückgängig gemacht.")
      GameStatus.Redone.message should be("Schritt wiederhergestellt.")
      GameStatus.Quit.message should be("Das Spiel wurde beendet.")
    }
  }
}
