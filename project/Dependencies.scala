import sbt.*

object Dependencies {

  object V {
    val scala = "3.9.0"

    /**
     * The ankka this release builds against. `-Dankka.version=<v>` overrides it, for a locally
     * published one.
     */
    val ankka = sys.props.getOrElse("ankka.version", "0.21.0")

    val logback = "1.6.3"
    val munit   = "1.3.6"
  }

  val ankkaSdk     = "cloud.ankka" %% "ankka-sdk"     % V.ankka
  val ankkaRuntime = "cloud.ankka" %% "ankka-runtime" % V.ankka
  val ankkaHttp    = "cloud.ankka" %% "ankka-http"    % V.ankka
  val ankkaTestkit = "cloud.ankka" %% "ankka-testkit" % V.ankka

  val logback = "ch.qos.logback" % "logback-classic" % V.logback
  val munit   = "org.scalameta" %% "munit"           % V.munit
}
