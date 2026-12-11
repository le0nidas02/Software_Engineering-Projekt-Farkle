package de.htwg.se.farkle.controller

import de.htwg.se.farkle.model.Dice

// What happened last, so every view can tell the player (like GameStatus in the Sudoku reference)
enum GameStatus {
  case Idle, Rolled, InvalidKeep, RollFirst, KeepFirst, NothingToBank, Undone, Redone
  case Kept(points: Int)
  case Banked(player: String, points: Int)
  case Bust(dice: List[Dice])

  def message: String = this match {
    case Idle                   => "Mit r würfeln."
    case Rolled                 => "Wähle Würfel mit Punkten, zum Beispiel k 1 2."
    case Kept(points)           => s"$points Punkte behalten. Mit r weiterwürfeln oder mit b sichern."
    case Banked(player, points) => s"$player sichert $points Punkte. Der nächste Spieler ist dran."
    case Bust(_)                => "Bust: Dieser Wurf bringt keine Punkte. Die Punkte des Zuges sind verloren, der nächste Spieler ist dran."
    case InvalidKeep            => "Ungültige Auswahl. Es dürfen nur Würfel behalten werden, die Punkte bringen."
    case RollFirst              => "Erst mit r würfeln."
    case KeepFirst              => "Erst Würfel mit k behalten."
    case NothingToBank          => "Noch keine Punkte zum Sichern. Erst würfeln und Würfel behalten."
    case Undone                 => "Letzter Schritt rückgängig gemacht."
    case Redone                 => "Schritt wiederhergestellt."
  }
}
