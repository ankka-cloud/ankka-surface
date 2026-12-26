package ankka.surface

import ankka.core.effect.ViewEffect
import ankka.testkit.{EventSourcedTestKit, ViewTestKit}
import Fixtures.*

/** The rows with no projection: each event reaches the handler with the row it holds. */
class SurfaceRowsSuite extends munit.FunSuite:

  test("the row is the surface as the entity would answer it") {
    val kit = ViewTestKit(Rows)
    val move = Move(
      shape = Some("shelf"),
      anchor = Some(Anchor("theme", "newcastle")),
      request = Some("anything about Newcastle"),
      at = t(1)
    )
    kit.change("s-1", SurfaceEvent.Opened("trevor", "home", t0)): Unit
    kit.change("s-1", SurfaceEvent.Moved(move)): Unit
    val expected = Surface
      .empty("s-1")
      .applyEvent(SurfaceEvent.Opened("trevor", "home", t0), 3)
      .applyEvent(SurfaceEvent.Moved(move), 3)
    assertEquals(kit.row("s-1"), Some(expected))
    assertEquals(kit.row("s-1").map(_.version), Some(2L))
    assertEquals(kit.row("s-1").map(_.rail.map(_.text)), Some(List("anything about Newcastle")))
  }

  test("a close changes nothing, and the deletion that follows removes the row") {
    val kit = ViewTestKit(Rows)
    kit.change("s-1", SurfaceEvent.Opened("trevor", "home", t0)): Unit
    assertEquals(kit.change("s-1", SurfaceEvent.Closed(t(1))), ViewEffect.Ignore)
    assertEquals(kit.deleted("s-1"), ViewEffect.DeleteRow)
    assertEquals(kit.row("s-1"), None)
  }

  test("the row after moves by two steerers is what the entity answers, steerers included") {
    val entity = EventSourcedTestKit.of(Surfaces, "s-1")
    entity.call(Surfaces.open)(Open("the-group", None, t0)): Unit
    entity.call(Surfaces.move)(
      Move(shape = Some("shelf"), request = Some("one"), at = t(1), steerer = Some("ana"))
    ): Unit
    entity.call(Surfaces.move)(
      Move(shape = Some("item"), request = Some("two"), at = t(2), steerer = Some("ben"))
    ): Unit
    val kit = ViewTestKit(Rows)
    entity.allEvents.foreach(event => kit.change("s-1", event): Unit)
    assertEquals(kit.row("s-1"), Some(entity.currentState))
    assertEquals(kit.row("s-1").flatMap(_.movedBy), Some("ben"))
    assertEquals(
      kit.row("s-1").map(_.rail.map(_.steerer)),
      Some(List(Some("ben"), Some("ana")))
    )
  }
