package net.prototux.aare.devlog

/** Public bridge over internal [LogRedactor] for LimoPlay diagnostic bundle export. */
object DevLogRedactor {
    private val redactor = LogRedactor()

    fun redact(line: String): String = redactor.redact(line)
}
