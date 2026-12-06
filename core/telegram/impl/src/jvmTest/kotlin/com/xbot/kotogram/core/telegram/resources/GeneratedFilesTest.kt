package com.xbot.kotogram.core.telegram.resources

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import io.github.vinceglb.filekit.PlatformFile
import io.xbot.tdlib.api.FinishFileGeneration
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.InputFileGenerated
import io.xbot.tdlib.api.InputFileLocal
import io.xbot.tdlib.api.UpdateFileGenerationStart
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

class GeneratedFilesTest {
    private val root = Files.createTempDirectory("kotogram-generated").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aPickedFileIsCopiedWhereTdlibAsks() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val destination = Path.of(root, "generated.txt").toString()
        val input = account.koinScope.get<GeneratedFiles>().add("picked.txt", 3) { File(it).writeText("abc") }

        tdLib.sendUpdate(client, generationStart(input, destination))
        awaitCondition { tdLib.requestsOf(client).any { it is FinishFileGeneration } }

        assertEquals(
            FinishFileGeneration(generationId = GENERATION, error = null),
            tdLib.requestsOf(client).filterIsInstance<FinishFileGeneration>().single(),
        )
        assertEquals("abc", File(destination).readText())
    }

    @Test
    fun aFailedCopyIsReportedToTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val destination = Path.of(root, "generated.txt").toString()
        val input = account.koinScope.get<GeneratedFiles>().add("picked.txt", 3) { throw IOException("Gone") }

        tdLib.sendUpdate(client, generationStart(input, destination))
        awaitCondition { tdLib.requestsOf(client).any { it is FinishFileGeneration } }

        assertEquals("Gone", tdLib.requestsOf(client).filterIsInstance<FinishFileGeneration>().single().error?.message)
    }

    @Test
    fun aLocalFileIsSentByItsPath() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val file = Files.createTempFile(Path.of(root), "picked", ".txt").toString()

        val input = account.koinScope.get<FileRepository>().inputFile(PlatformFile(file)).getOrNull()

        assertEquals(InputFileLocal(path = file), input)
    }

    private fun generationStart(
        input: InputFile,
        destination: String,
    ) = UpdateFileGenerationStart(
        generationId = GENERATION,
        originalPath = "picked.txt",
        destinationPath = destination,
        conversion = (input as InputFileGenerated).conversion,
    )

    private companion object {
        const val GENERATION = 5L
    }
}
