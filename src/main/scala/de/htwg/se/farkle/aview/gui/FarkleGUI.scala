package de.htwg.se.farkle.aview.gui

import de.htwg.se.farkle.controller.controllerComponent.{ControllerInterface, GameStatus}
import de.htwg.se.farkle.model.gameComponent.GameInterface
import de.htwg.se.farkle.util.Observer
import scala.swing._
import scala.swing.event.ButtonClicked
import java.awt.Color

class FarkleGUI(controller: ControllerInterface) extends MainFrame with Observer {
  controller.add(this)
  
  title = "Kingdom Come: Farkle"
  preferredSize = new Dimension(720, 440)

  // Beenden beendet das ganze Spiel; das X des Fensters (closeOperation) schließt nur die GUI
  val exitAction = Action("Beenden") { controller.quit() }

  // Das Schließen des Fensters schließt nur die GUI, die TUI läuft weiter
  override def closeOperation(): Unit = dispose()

  override def dispose(): Unit = {
    helpFrame.dispose()
    controller.remove(this)
    super.dispose()
  }

  val undoAction = Action("Undo (z)") { controller.undo() }
  val redoAction = Action("Redo (y)") { controller.redo() }

  menuBar = new MenuBar {
    contents += new Menu("Spiel") { contents += new MenuItem(exitAction) }
    contents += new Menu("Bearbeiten") {
      contents += new MenuItem(undoAction)
      contents += new MenuItem(redoAction)
    }
  }

  val turnLabel = new Label("Am Zug: Player 1")
  turnLabel.font = new Font("Arial", 1, 20)
  
  val scoreLabel = new Label("Turn Score: 0 | Total: P1 [0] vs P2 [0]")
  scoreLabel.font = new Font("Arial", 0, 14)
  scoreLabel.foreground = Color.DARK_GRAY

  // Hot dice
  val infoLabel = new Label(" ")
  infoLabel.font = new Font("Arial", 1, 14)
  
  // Kleine Vorschau: Punkte, die die ausgewählten Würfel bringen würden, 0 bei einer ungültigen Auswahl
  val estimateLabel = new Label("Punkte für die Auswahl: 0")
  estimateLabel.font = new Font("Arial", 0, 13)
  estimateLabel.foreground = Color.DARK_GRAY

  val dicePanel = new DicePanel(controller)
  dicePanel.onSelectionChanged = () => updateEstimate()
  
  val rollButton = new Button("Würfeln (r)")
  val keepButton = new Button("Auswahl behalten (k)")
  val bankButton = new Button("Bank (b)")
  val helpButton = new Button("Hilfe (h)")

  // Regelfenster: nicht modal, damit das Spiel benutzbar bleibt, solange es offen ist
  val helpText = new TextArea(controller.rules.map(rule => s"- $rule").mkString("\n")) {
    editable = false
    font = new Font("Arial", 0, 14)
    border = Swing.EmptyBorder(16, 16, 16, 16)
  }
  val helpFrame = new Frame {
    title = "Regeln"
    contents = helpText
  }

  val buttons = List(rollButton, keepButton, bankButton, helpButton)
  buttons.foreach { btn =>
    btn.font = new Font("Arial", 1, 14)
    btn.preferredSize = new Dimension(160, 45)
  }

  listenTo(rollButton, keepButton, bankButton, helpButton)
  reactions += {
    case ButtonClicked(`rollButton`) => 
      infoLabel.text = " " // Fehler beim Würfeln löschen
      controller.rollDice()
    case ButtonClicked(`keepButton`) => 
      // Eine ungültige Auswahl meldet der Controller über gameStatus
      controller.keep(dicePanel.selectedIndices.toList.sorted)
    case ButtonClicked(`bankButton`) => 
      infoLabel.text = " "
      controller.bank()
    case ButtonClicked(`helpButton`) =>
      helpFrame.pack()
      helpFrame.centerOnScreen()
      helpFrame.visible = true
  }

  val statusPanel = new BoxPanel(Orientation.Vertical) {
    contents += turnLabel
    contents += Swing.VStrut(5) 
    contents += scoreLabel
    contents += Swing.VStrut(5)
    contents += estimateLabel
    contents += Swing.VStrut(10)
    contents += infoLabel // NEU hinzugefügt
    border = Swing.EmptyBorder(20, 20, 10, 20)
    background = new Color(245, 245, 250)
  }

  val actionPanel = new FlowPanel {
    contents += rollButton
    contents += keepButton
    contents += bankButton
    contents += helpButton
    border = Swing.EmptyBorder(10, 20, 20, 20)
    background = new Color(245, 245, 250)
  }

  contents = new BorderPanel {
    add(statusPanel, BorderPanel.Position.North)
    add(dicePanel, BorderPanel.Position.Center)
    add(actionPanel, BorderPanel.Position.South)
  }

  override def update(): Unit = {
    if (controller.gameStatus == GameStatus.Quit) dispose()
    else redrawAll()
  }

  private def redrawAll(): Unit = {
    val game = controller.game
    val p1Score = game.players(0).score
    val p2Score = game.players(1).score
    
    turnLabel.text = s" Am Zug: ${game.currentPlayer.name}"
    scoreLabel.text = s" Turn Score: ${game.turnScore}   |    Total: ${game.players(0).name} [ $p1Score ] vs ${game.players(1).name} [ $p2Score ]"
    
    // Meldungen: Bust (mit den gewürfelten Augen), ungültige Auswahl, Hot Dice
    controller.gameStatus match {
      case bust: GameStatus.Bust =>
        infoLabel.text = "<html><body style='width:520px'>" + bustLines(bust).mkString("<br>") + "</body></html>"
        infoLabel.foreground = Color.RED
      case _ => updateInfo(game)
    }

    dicePanel.clearSelection()
    dicePanel.redraw()
    updateEstimate()
  }

  def updateEstimate(): Unit = {
    val points = controller.previewPoints(dicePanel.selectedIndices.toList.sorted)
    estimateLabel.text = s"Punkte für die Auswahl: $points"
  }

  // Frühere Busts zuerst, damit die Würfe in der Reihenfolge erscheinen, in der sie passiert sind
  def bustLines(bust: GameStatus.Bust): List[String] =
    bust.before.map(bustLines).getOrElse(Nil) :+
      s"Bust bei ${bust.player}, gewürfelt: ${bust.dice.map(_.value).mkString(", ")}. Die Punkte des Zuges sind verloren."

  private def updateInfo(game: GameInterface): Unit = {
    if (controller.gameStatus == GameStatus.InvalidKeep) {
      infoLabel.text = " " + GameStatus.InvalidKeep.message
      infoLabel.foreground = Color.RED
    } else if (game.dice.isEmpty && game.turnScore > 0 && game.activeDice == 6) {
      // Hot Dice nur, wenn nach dem Behalten wieder alle sechs Würfel verfügbar sind
      infoLabel.text = " HOT DICE! Du hast alle Würfel abgeräumt. Würfle neu!"
      infoLabel.foreground = new Color(220, 100, 0)
    } else {
      infoLabel.text = " "
    }
  }

  update()
}