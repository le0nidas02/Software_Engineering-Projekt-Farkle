package de.htwg.se.farkle.controller.controllerComponent

import de.htwg.se.farkle.model.gameComponent.GameInterface
import de.htwg.se.farkle.util.Observer

trait ControllerInterface {
  def game: GameInterface
  def gameStatus: GameStatus
  def rules: List[String]
  def rollDice(): Unit
  def keep(indices: List[Int]): Unit // Indizes beginnen bei 1, so wie der Spieler sie sieht
  def bank(): Unit
  def undo(): Unit
  def redo(): Unit
  def quit(): Unit
  def previewPoints(indices: List[Int]): Int
  def add(observer: Observer): Unit
  def remove(observer: Observer): Unit
}
