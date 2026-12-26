package ankka.surface

import com.github.plokhotnyuk.jsoniter_scala.core.{readFromString, JsonValueCodec}
import ankka.core.{Codecs, EntityId}
import ankka.http.*
import ankka.runtime.ProjectionRuntime
import ankka.sdk.ComponentClient
import ankka.testkit.{AnkkaTestKit, LogCapturing}
import Fixtures.*

import java.net.URI
import java.net.http.{HttpClient, HttpRequest as JdkRequest, HttpResponse as JdkResponse}
import java.time.Clock
import scala.concurrent.duration.DurationInt

// docs:start steered
/** Moves and says under the name of the signed-in caller, whatever steerer the body names. */
final class SteeredEndpoint(
    val acl: Acl,
    client: ComponentClient,
    interpreter: Interpreter,
    clock: Clock = Clock.systemUTC()
) extends HttpEndpoint("/steered"):

  private given JsonValueCodec[MoveBody] = Codecs.make[MoveBody]
  private given JsonValueCodec[SayBody]  = Codecs.make[SayBody]
  private given JsonValueCodec[Surface]  = Codecs.make[Surface]
  private given JsonValueCodec[Said]     = Codecs.make[Said]

  private def surface(id: String) = client.forEventSourcedEntity(EntityId(id))

  postBody("/{id}/moves") { (id: String, body: MoveBody) =>
    val move = body.toMove(clock.instant()).bySteerer(Some(principal.subject))
    surface(id).call(Surfaces.move).invoke(move)
  }

  postBody("/{id}/say") { (id: String, body: SayBody) =>
    val caller = Some(principal.subject)
    val before = surface(id).call(Surfaces.get).invoke()
    interpreter.interpret(before, body.text, caller) match
      case Interpretation.Understood(move) =>
        val whole = move
          .withRequest(body.text)
          .at(clock.instant())
          .fromUtterance(body.utterance)
          .bySteerer(caller)
        Said(understood = true, None, surface(id).call(Surfaces.move).invoke(whole))
      case Interpretation.NotUnderstood(reason) =>
        Said(understood = false, Some(reason), before)
  }
// docs:end steered

/** The documentation's route in front of a shared surface, over real HTTP. */
class SteeredEndpointSuite extends munit.FunSuite with LogCapturing:

  override val munitTimeout = 4.minutes

  private given JsonValueCodec[Surface] = Codecs.make[Surface]
  private given JsonValueCodec[Said]    = Codecs.make[Said]

  // Stands in for a verified sign-in: the header is the caller.
  private val signedIn = Acl.Authenticate(
    _.header("X-Signed-In") match
      case Some(name) => AuthDecision.Allow(Principal(name))
      case None       => AuthDecision.Unauthenticated("sign in")
  )

  private var testKit: AnkkaTestKit = null
  private var server: HttpServer    = null
  private val http                  = HttpClient.newBuilder().build()

  override def beforeAll(): Unit =
    server = HttpServer.at("127.0.0.1", 0)(clients =>
      SteeredEndpoint(signedIn, clients.componentClient, OnlyFrom("ana"))
    )
    testKit = AnkkaTestKit.start(
      Seq(Surfaces.descriptor, Rows.descriptor),
      Seq(server, ProjectionRuntime())
    )

  override def afterAll(): Unit = if testKit != null then testKit.stop()

  private def post(path: String, caller: Option[String], json: String): (Int, String) =
    val port = server.boundPort.getOrElse(fail("server did not bind"))
    val builder = JdkRequest
      .newBuilder(URI.create(s"http://127.0.0.1:$port/steered$path"))
      .header("Content-Type", "application/json")
      .POST(JdkRequest.BodyPublishers.ofString(json))
    caller.foreach(name => builder.header("X-Signed-In", name))
    val response = http.send(builder.build(), JdkResponse.BodyHandlers.ofString())
    (response.statusCode, response.body)

  test("the documentation's route steers as the signed-in caller, not as the body says") {
    val _ = testKit.componentClient
      .forEventSourcedEntity(EntityId("s-1"))
      .call(Surfaces.open)
      .invoke(Open("the-group", None, t0))
    val claimed = """{"shape":"shelf","steerer":"ana"}"""
    assertEquals(post("/s-1/moves", None, claimed)._1, 401)
    val (status, body) = post("/s-1/moves", Some("ben"), claimed)
    assertEquals(status, 200, body)
    assertEquals(readFromString[Surface](body).movedBy, Some("ben"))

    val words       = """{"text":"newcastle","steerer":"ana"}"""
    val (ben, said) = post("/s-1/say", Some("ben"), words)
    assertEquals(ben, 200, said)
    assert(!readFromString[Said](said).understood, said)
    val (ana, answer) = post("/s-1/say", Some("ana"), words)
    assertEquals(ana, 200, answer)
    assertEquals(readFromString[Said](answer).surface.rail.map(_.steerer), List(Some("ana")))
  }
