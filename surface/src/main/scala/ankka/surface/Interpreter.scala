package ankka.surface

import scala.annotation.unused

/** What an interpreter made of a request: a move, or a reason it could make none. */
enum Interpretation:
  case Understood(move: Move)
  case NotUnderstood(reason: String)

/**
 * The seam a consumer fills: from the surface as it stands and the words a person said or typed, a
 * move. The library ships none. An interpreter never acts past the surface: an act it hears becomes
 * `pending`, and committing it is the consumer's own route.
 *
 * The endpoint calls the method that is told the steerer: who said the words, when the device named
 * one. It hands on to the other unless it is overridden, so an interpreter that does not care who
 * spoke writes only the first.
 */
trait Interpreter:
  def interpret(surface: Surface, text: String): Interpretation

  def interpret(
      surface: Surface,
      text: String,
      @unused steerer: Option[String]
  ): Interpretation =
    interpret(surface, text)
