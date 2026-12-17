package de.htwg.se.farkle.controller.controllerComponent

import de.htwg.se.farkle.model.gameComponent.Dice

// Was zuletzt passiert ist, damit jede View es dem Spieler sagen kann (wie GameStatus im Sudoku-Beispiel).
// Ein sealed trait statt eines Scala-3-enum, weil Stryker4s keine enums parsen kann.
sealed trait GameStatus {
  def message: String
}

object GameStatus {
  case object Idle extends GameStatus { val message = "Mit r würfeln." }
  case object Rolled extends GameStatus { val message = "Wähle Würfel mit Punkten, zum Beispiel k 1 2." }
  case object InvalidKeep extends GameStatus { val message = "Ungültige Auswahl. Es dürfen nur Würfel behalten werden, die Punkte bringen." }
  case object RollFirst extends GameStatus { val message = "Erst mit r würfeln." }
  case object KeepFirst extends GameStatus { val message = "Erst Würfel mit k behalten." }
  case object NothingToBank extends GameStatus { val message = "Noch keine Punkte zum Sichern. Erst würfeln und Würfel behalten." }
  case object Undone extends GameStatus { val message = "Letzter Schritt rückgängig gemacht." }
  case object Redone extends GameStatus { val message = "Schritt wiederhergestellt." }
  case object Quit extends GameStatus { val message = "Das Spiel wurde beendet." }

  case class Kept(points: Int) extends GameStatus {
    val message = s"$points Punkte behalten. Mit r weiterwürfeln oder mit b sichern."
  }
  case class Banked(player: String, points: Int) extends GameStatus {
    val message = s"$player sichert $points Punkte. Für den nächsten Spieler wurde schon gewürfelt."
  }
  // before: ein Bust direkt vor diesem (der automatische Wurf des nächsten Spielers kann auch ein Bust sein)
  case class Bust(player: String, dice: List[Dice], before: Option[Bust] = None) extends GameStatus {
    val message = s"Bust bei $player: Der Wurf bringt keine Punkte, die Punkte des Zuges sind verloren."
  }
}
