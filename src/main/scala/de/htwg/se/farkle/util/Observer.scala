package de.htwg.se.farkle.util

import scala.util.Try

trait Observer {
  def update(): Unit
}

trait Observable {
  var subscribers: Vector[Observer] = Vector()
  
  def add(s: Observer): Unit = subscribers = subscribers :+ s
  
  def remove(s: Observer): Unit = subscribers = subscribers.filterNot(_ == s)
  
  // A failing view must not take the other views down with it
  def notifyObservers(): Unit = subscribers.foreach { o =>
    Try(o.update()).failed.foreach { e =>
      Console.err.println(s"View ${o.getClass.getSimpleName} failed to update: ${e.getMessage}")
    }
  }
}