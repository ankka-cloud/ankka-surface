package ankka.surface

import com.github.plokhotnyuk.jsoniter_scala.core.JsonValueCodec
import ankka.core.{Codecs, EntityId}
import ankka.http.*
import ankka.core.shape.ShapeOf
import ankka.runtime.ViewClient
import ankka.sdk.ComponentClient

import java.time.Clock

/**
 * Give a surface its owner, a person or a group, and its first shape; the vocabulary's home shape
 * when none is named.
 */
final case class OpenBody(owner: String, shape: Option[String] = None)

/** A move, as a device sends it: the contract's `Move`, with the time stamped by the endpoint. */
final case class MoveBody(
    shape: Option[String] = None,
    anchor: Option[Anchor] = None,
    clearAnchor: Boolean = false,
    modifiers: Map[String, String] = Map.empty,
    clearModifiers: List[String] = Nil,
    pending: Option[Pending] = None,
    clearPending: Boolean = false,
    request: Option[String] = None,
    utterance: Option[String] = None,
    steerer: Option[String] = None
):
  def toMove(at: java.time.Instant): Move =
    Move(
      shape,
      anchor,
      clearAnchor,
      modifiers,
      clearModifiers,
      pending,
      clearPending,
      request,
      at,
      utterance,
      steerer
    )

/**
 * Words said or typed; `utterance` names the utterance they belong to while it is still being
 * heard, and `steerer` who said them.
 */
final case class SayBody(
    text: String,
    utterance: Option[String] = None,
    steerer: Option[String] = None
)
final case class SetFocusBody(device: String, fields: Map[String, String])

/** A device showing the surface; `steerer` names whose device it is. */
final case class ShowBody(
    device: String,
    deviceClass: String,
    room: Boolean = false,
    steerer: Option[String] = None
)
final case class HideBody(device: String)

/** What `/say` answers: whether the words were understood, why not, and the surface now. */
final case class Said(understood: Boolean, reason: Option[String], surface: Surface)

/** What `/hear` answers: the interpreter's move for the words, with nothing persisted. */
final case class Heard(understood: Boolean, reason: Option[String], move: Option[Move])

/**
 * The surface over HTTP, as `specs/001-surface/contracts/surface-http.md` gives it, under the
 * prefix and the ACL the consumer chooses. Every command's time is stamped here, from the clock the
 * consumer may replace, so the entity reads none.
 */
final class SurfaceEndpoint(
    prefix: String,
    val acl: Acl,
    client: ComponentClient,
    views: ViewClient,
    surfaces: SurfaceCompanion,
    rows: SurfaceRowsCompanion,
    interpreter: Interpreter,
    clock: Clock = Clock.systemUTC(),
    focus: Option[FocusLane] = None
) extends HttpEndpoint(prefix):

  import SurfaceEndpoint.given

  private def surface(id: String) = client.forEventSourcedEntity(EntityId(id))
  private def now                 = clock.instant()

  /** What `/say` and `/hear` refuse before the interpreter is asked anything. */
  private def refuseUnsaid(body: SayBody): Unit =
    if body.text.isBlank then throw HttpProblem.badRequest("nothing was said")
    if body.steerer.exists(_.isBlank) then throw HttpProblem.badRequest("a steerer needs a name")

  get("/") { () =>
    val owner = query.required[String]("owner")
    views.forView(rows).ask(rows.byOwner, "owner" -> owner)
  }

  get("/{id}") { (id: String) =>
    surface(id).call(surfaces.get).invoke()
  }

  // The row watched, as ankka serves a watch: `row`, `caught-up`, `removed`, `ended`. Read first,
  // so a surface nobody opened is 404 rather than an empty stream.
  sseEvents("/{id}/stream") { (id: String) =>
    val _ = surface(id).call(surfaces.get).invoke()
    views.forView(rows).watchRow(id).asSse
  }

  postBody("/{id}/open") { (id: String, body: OpenBody) =>
    surface(id).call(surfaces.open).invoke(Open(body.owner, body.shape, now))
  }

  postBody("/{id}/moves") { (id: String, body: MoveBody) =>
    surface(id).call(surfaces.move).invoke(body.toMove(now))
  }

  postBody("/{id}/say") { (id: String, body: SayBody) =>
    refuseUnsaid(body)
    val before = surface(id).call(surfaces.get).invoke()
    interpreter.interpret(before, body.text, body.steerer) match
      case Interpretation.Understood(move) =>
        // The interpreter says what to show, not who asked: the say's own names win.
        val whole = move
          .withRequest(body.text)
          .at(now)
          .fromUtterance(body.utterance)
          .bySteerer(body.steerer)
        val after = surface(id).call(surfaces.move).invoke(whole)
        Said(understood = true, None, after)
      case Interpretation.NotUnderstood(reason) =>
        Said(understood = false, Some(reason), before)
  }

  // The interpreter alone, nothing persisted: a device tries words it is not sure of, or a partial.
  postBody("/{id}/hear") { (id: String, body: SayBody) =>
    refuseUnsaid(body)
    val before = surface(id).call(surfaces.get).invoke()
    interpreter.interpret(before, body.text, body.steerer) match
      case Interpretation.Understood(move)      => Heard(understood = true, None, Some(move))
      case Interpretation.NotUnderstood(reason) => Heard(understood = false, Some(reason), None)
  }

  // The focus lane, when the consumer registered one: the latest value beside the surface.
  focus.foreach { lane =>
    def focusOf(id: String) = client.forKeyValueEntity(EntityId(id))

    get("/{id}/focus") { (id: String) =>
      val _ = surface(id).call(surfaces.get).invoke()
      focusOf(id).call(lane.focuses.get).invoke()
    }

    putBody("/{id}/focus") { (id: String, body: SetFocusBody) =>
      val _ = surface(id).call(surfaces.get).invoke()
      focusOf(id).call(lane.focuses.set).invoke(SetFocus(body.device, body.fields, now))
    }

    sseEvents("/{id}/focus/stream") { (id: String) =>
      val _ = surface(id).call(surfaces.get).invoke()
      views.forView(lane.rows).watchRow(id).asSse
    }
  }

  postBody("/{id}/show") { (id: String, body: ShowBody) =>
    surface(id)
      .call(surfaces.show)
      .invoke(Show(body.device, body.deviceClass, body.room, now, body.steerer))
  }

  postBody("/{id}/hide") { (id: String, body: HideBody) =>
    surface(id).call(surfaces.hide).invoke(Hide(body.device, now))
  }

  delete("/{id}") { (id: String) =>
    surface(id).call(surfaces.close).invoke(Close(now))
  }

/**
 * The codecs and the shapes ankka describes the routes by, each derived once, here. Left to the
 * routes, a shape is expanded at every route that names its type, and together they take the
 * endpoint's constructor past the 64 KB the JVM allows one method.
 */
object SurfaceEndpoint:
  private given JsonValueCodec[Surface]         = Codecs.make[Surface]
  private given JsonValueCodec[Vector[Surface]] = Codecs.make[Vector[Surface]]
  private given JsonValueCodec[OpenBody]        = Codecs.make[OpenBody]
  private given JsonValueCodec[MoveBody]        = Codecs.make[MoveBody]
  private given JsonValueCodec[SayBody]         = Codecs.make[SayBody]
  private given JsonValueCodec[ShowBody]        = Codecs.make[ShowBody]
  private given JsonValueCodec[HideBody]        = Codecs.make[HideBody]
  private given JsonValueCodec[Said]            = Codecs.make[Said]
  private given JsonValueCodec[Heard]           = Codecs.make[Heard]
  private given JsonValueCodec[Focus]           = Codecs.make[Focus]
  private given JsonValueCodec[SetFocusBody]    = Codecs.make[SetFocusBody]

  private given ShapeOf[Surface]      = ShapeOf.derived
  private given ShapeOf[OpenBody]     = ShapeOf.derived
  private given ShapeOf[MoveBody]     = ShapeOf.derived
  private given ShapeOf[SayBody]      = ShapeOf.derived
  private given ShapeOf[ShowBody]     = ShapeOf.derived
  private given ShapeOf[HideBody]     = ShapeOf.derived
  private given ShapeOf[Said]         = ShapeOf.derived
  private given ShapeOf[Heard]        = ShapeOf.derived
  private given ShapeOf[Focus]        = ShapeOf.derived
  private given ShapeOf[SetFocusBody] = ShapeOf.derived
