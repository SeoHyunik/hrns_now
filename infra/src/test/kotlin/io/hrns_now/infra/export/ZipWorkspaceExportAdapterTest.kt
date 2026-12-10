package io.hrns_now.infra.export

import io.hrns_now.core.domain.model.ProjectId
import io.hrns_now.core.port.WorkspaceExportExclusions
import io.hrns_now.core.port.WorkspaceExportResult
import java.io.IOException
import java.nio.file.DirectoryIteratorException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.attribute.AclEntry
import java.nio.file.attribute.AclEntryPermission
import java.nio.file.attribute.AclEntryType
import java.nio.file.attribute.AclFileAttributeView
import java.nio.file.attribute.PosixFileAttributeView
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.util.zip.ZipFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assume.assumeTrue
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ZipWorkspaceExportAdapterTest {
    private lateinit var root: Path
    private lateinit var output: Path
    private val adapter = ZipWorkspaceExportAdapter()
    private val project = ProjectId("sample")
    private val createdAt = Instant.parse("2026-07-24T00:00:00Z")
    private val included = listOf(
        "2026-07-23/DAILY_HANDOFF.md",
        "2026-07-23/REQUEST_INBOX.md",
        "2026-07-23/REQUEST_STRUCTURED.md",
        "2026-07-23/TODAY_STRATEGY.md",
        "2026-07-23/WORKFLOW_STATE.json",
        "2026-07-24/REQUEST_INBOX.md",
        "2026-07-24/TODAY_STRATEGY.md",
        "2026-07-24/WORKFLOW_STATE.json",
    )
    private val missing = listOf("2026-07-24/DAILY_HANDOFF.md")
    private val excluded = WorkspaceExportExclusions(logs = 2, legacy = 1, unknown = 3, links = 0)

    @BeforeTest
    fun setUp() {
        root = Files.createTempDirectory("hrns-workspace-")
        output = Files.createTempDirectory("hrns-export-")
        for (name in included + listOf(
            "2026-07-23/logs/a.log",
            "2026-07-23/WORKDAY_STATE.json",
            "2026-07-23/notes.txt",
            "logs/2026-07-23/run.log",
            "readme.txt",
        )) {
            val path = root.resolve(name)
            Files.createDirectories(path.parent)
            Files.writeString(path, "내용 $name\r\n")
        }
        Files.createDirectory(root.resolve("misc"))
    }

    @AfterTest
    fun tearDown() {
        if (::root.isInitialized) deleteTree(root)
        if (::output.isInitialized) deleteTree(output)
    }

    @Test
    fun `미리보기는 허용 파일과 누락 및 제외 집계를 반환한다`() {
        val preview = assertNotNull(adapter.preview(root))
        assertEquals(listOf(LocalDate.of(2026, 7, 23), LocalDate.of(2026, 7, 24)), preview.dates)
        assertEquals(included, preview.files.map { it.path })
        assertEquals(included.sumOf { Files.size(root.resolve(it)) }, preview.totalBytes)
        assertEquals(missing, preview.missingRequired)
        assertEquals(excluded, preview.excluded)
    }

    @Test
    fun `ZIP은 허용 파일의 원본 바이트와 일치하는 manifest를 담는다`() {
        val destination = output.resolve("export.zip")
        val result = assertIs<WorkspaceExportResult.Exported>(export(destination))
        assertEquals(destination, result.destination)
        assertEquals(included, result.files.map { it.path })
        assertEquals(missing, result.missingRequired)
        assertEquals(excluded, result.excluded)
        assertEquals(emptyList(), result.changedDuringExport)

        ZipFile(destination.toFile()).use { zip ->
            val manifestName = "HRNS_EXPORT_MANIFEST.json"
            assertEquals(included + manifestName, zip.entries().toList().map { it.name })
            val manifestText = zip.getInputStream(zip.getEntry(manifestName)).bufferedReader().use { it.readText() }
            val manifest = Json.parseToJsonElement(manifestText).jsonObject
            assertEquals("hrns-workspace-export/1", manifest.getValue("schema").jsonPrimitive.content)
            assertEquals(createdAt.toString(), manifest.getValue("created_at").jsonPrimitive.content)
            assertEquals(project.value, manifest.getValue("project_id").jsonPrimitive.content)
            assertEquals("daily files only; not a complete backup", manifest.getValue("scope").jsonPrimitive.content)
            assertEquals(missing, manifest.getValue("missing_required").jsonArray.map { it.jsonPrimitive.content })
            assertEquals(0, manifest.getValue("changed_during_export").jsonArray.size)
            val counts = manifest.getValue("excluded").jsonObject.mapValues { it.value.jsonPrimitive.content.toInt() }
            assertEquals(mapOf("logs" to 2, "legacy" to 1, "unknown" to 3, "links" to 0), counts)

            val entries = manifest.getValue("files").jsonArray.map { it.jsonObject }
            assertEquals(included, entries.map { it.getValue("path").jsonPrimitive.content })
            for ((path, entry) in included.zip(entries)) {
                val bytes = zip.getInputStream(zip.getEntry(path)).use { it.readBytes() }
                assertContentEquals(Files.readAllBytes(root.resolve(path)), bytes)
                val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
                    .joinToString(separator = "") { byte -> "%02x".format(byte) }
                assertEquals(hash, entry.getValue("sha256").jsonPrimitive.content)
                assertEquals(bytes.size.toLong(), entry.getValue("size").jsonPrimitive.content.toLong())
            }
        }
    }

    @Test
    fun `내보내기 전후 Workspace의 파일 경로와 바이트가 같다`() {
        val before = workspaceFiles()
        assertIs<WorkspaceExportResult.Exported>(export(output.resolve("export.zip")))
        assertEquals(before, workspaceFiles())
    }

    @Test
    fun `기존 대상은 보존되고 임시 파일은 남지 않는다`() {
        val original = byteArrayOf(1, 42, 0)
        val destination = Files.write(output.resolve("export.zip"), original)
        assertEquals(WorkspaceExportResult.DestinationExists, export(destination))
        assertContentEquals(original, Files.readAllBytes(destination))
        assertEquals(listOf(destination), Files.list(output).use { it.toList() })
    }

    @Test
    fun `Workspace 안의 대상에는 파일을 만들지 않는다`() {
        val before = workspaceFiles()
        val destination = root.resolve("2026-07-23/export.zip")
        assertEquals(WorkspaceExportResult.DestinationInsideWorkspace, export(destination))
        assertFalse(Files.exists(destination, NOFOLLOW_LINKS))
        assertEquals(before, workspaceFiles())
    }

    @Test
    fun `날짜 폴더 링크와 허용 이름의 파일 링크도 제외한다`() {
        try {
            Files.createSymbolicLink(
                root.resolve("2026-07-24/REQUEST_STRUCTURED.md"),
                root.resolve("2026-07-23/REQUEST_STRUCTURED.md"),
            )
            Files.createSymbolicLink(root.resolve("2026-07-25"), root.resolve("2026-07-23"))
        } catch (_: IOException) {
            assumeTrue(false)
        } catch (_: UnsupportedOperationException) {
            assumeTrue(false)
        }

        val preview = assertNotNull(adapter.preview(root))
        assertEquals(included, preview.files.map { it.path })
        assertEquals(excluded.copy(links = 2), preview.excluded)
        val destination = output.resolve("export.zip")
        val result = assertIs<WorkspaceExportResult.Exported>(export(destination))
        assertEquals(included, result.files.map { it.path })
        assertEquals(excluded.copy(links = 2), result.excluded)
    }

    @Test
    fun `대상 부모 폴더가 없으면 실패하고 파일을 만들지 않는다`() {
        val parent = output.resolve("missing")
        val destination = parent.resolve("export.zip")
        assertIs<WorkspaceExportResult.Failed>(export(destination))
        assertFalse(Files.exists(destination, NOFOLLOW_LINKS))
        assertFalse(Files.exists(parent, NOFOLLOW_LINKS))
    }

    @Test
    fun `날짜 폴더 목록을 읽을 수 없으면 미리보기가 null이다`() {
        val day = root.resolve("2026-07-23")
        val restore = try {
            restrictDirectoryListing(day)
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: UnsupportedOperationException) {
            null
        }
        assumeTrue(restore != null)
        try {
            val canList = try {
                Files.newDirectoryStream(day).use { it.iterator().hasNext() }
                true
            } catch (_: IOException) {
                false
            } catch (_: SecurityException) {
                false
            } catch (_: DirectoryIteratorException) {
                false
            }
            assumeTrue(!canList)
            assertNull(adapter.preview(root))
        } finally {
            requireNotNull(restore).invoke()
        }
    }

    @Test
    fun `파일시스템 루트가 대상이면 상위 폴더가 없어 실패한다`() {
        assertEquals(
            WorkspaceExportResult.Failed("대상 경로의 상위 폴더가 없습니다."),
            export(output.root),
        )
    }

    private fun restrictDirectoryListing(day: Path): (() -> Unit)? {
        val acl = Files.getFileAttributeView(day, AclFileAttributeView::class.java)
        if (acl != null) {
            val original = acl.acl
            val deny = AclEntry.newBuilder()
                .setType(AclEntryType.DENY)
                .setPrincipal(acl.owner)
                .setPermissions(AclEntryPermission.LIST_DIRECTORY, AclEntryPermission.READ_DATA)
                .build()
            acl.acl = listOf(deny) + original
            return { acl.acl = original }
        }

        val posix = Files.getFileAttributeView(day, PosixFileAttributeView::class.java) ?: return null
        val original = posix.readAttributes().permissions()
        posix.setPermissions(emptySet())
        return { posix.setPermissions(original) }
    }

    private fun export(destination: Path): WorkspaceExportResult = adapter.export(project, root, destination, createdAt)

    private fun workspaceFiles(): Map<Path, List<Byte>> = Files.walk(root).use { paths ->
        paths.filter { Files.isRegularFile(it, NOFOLLOW_LINKS) }.toList()
            .associate { root.relativize(it) to Files.readAllBytes(it).toList() }
    }

    private fun deleteTree(path: Path) {
        Files.walk(path).use { paths ->
            paths.toList().reversed().forEach { Files.deleteIfExists(it) }
        }
    }
}
