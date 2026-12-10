package io.hrns_now.infra.export

import io.hrns_now.core.domain.model.ProjectId
import io.hrns_now.core.port.WorkspaceExportExclusions
import io.hrns_now.core.port.WorkspaceExportFile
import io.hrns_now.core.port.WorkspaceExportPort
import io.hrns_now.core.port.WorkspaceExportPreview
import io.hrns_now.core.port.WorkspaceExportResult
import io.hrns_now.infra.WorkspaceDayDiscovery
import java.io.IOException
import java.nio.file.DirectoryIteratorException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Workspace의 날짜별 허용 파일과 manifest를 ZIP으로 내보낸다. */
class ZipWorkspaceExportAdapter(
    private val dayDiscovery: WorkspaceDayDiscovery = WorkspaceDayDiscovery(),
    private val json: Json = Json { prettyPrint = true; encodeDefaults = true },
) : WorkspaceExportPort {
    override fun preview(projectWorkspaceRoot: Path): WorkspaceExportPreview? = try {
        val scan = scan(projectWorkspaceRoot)
        WorkspaceExportPreview(
            scan.dates,
            scan.files.map { WorkspaceExportFile(it.entry, it.attributes.size()) },
            scan.missingRequired,
            scan.excluded,
        )
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } catch (_: DirectoryIteratorException) {
        null
    }

    override fun export(
        projectId: ProjectId,
        projectWorkspaceRoot: Path,
        destination: Path,
        createdAt: Instant,
    ): WorkspaceExportResult {
        return try {
            val root = projectWorkspaceRoot.toAbsolutePath().normalize()
            val target = destination.toAbsolutePath().normalize()
            if (target.startsWith(root)) return WorkspaceExportResult.DestinationInsideWorkspace

            val parent = target.parent
                ?: return WorkspaceExportResult.Failed("대상 경로의 상위 폴더가 없습니다.")
            val realParent = parent.toRealPath()
            val realRoot = if (Files.exists(root, NOFOLLOW_LINKS)) root.toRealPath() else root
            if (realParent.resolve(target.fileName).startsWith(realRoot)) {
                return WorkspaceExportResult.DestinationInsideWorkspace
            }
            val realTarget = realParent.resolve(target.fileName)
            if (Files.exists(realTarget, NOFOLLOW_LINKS)) return WorkspaceExportResult.DestinationExists

            val scan = scan(root)
            val temp = Files.createTempFile(realParent, ".hrns-export-", ".tmp")
            try {
                val manifest = writeZip(temp, scan, projectId, createdAt)
                try {
                    move(temp, realTarget)
                } catch (_: FileAlreadyExistsException) {
                    return WorkspaceExportResult.DestinationExists
                }
                WorkspaceExportResult.Exported(
                    target,
                    manifest.files.map { WorkspaceExportFile(it.path, it.size) },
                    manifest.missingRequired,
                    manifest.changedDuringExport,
                    scan.excluded,
                )
            } finally {
                Files.deleteIfExists(temp)
            }
        } catch (exception: DirectoryIteratorException) {
            failed(exception.cause ?: exception)
        } catch (exception: IOException) {
            failed(exception)
        } catch (exception: SecurityException) {
            failed(exception)
        }
    }

    private fun failed(exception: Exception) =
        WorkspaceExportResult.Failed(exception.message ?: "Workspace를 내보내지 못했습니다.")

    /** Windows에서 원자적 이동은 기존 대상을 교체할 수 있으므로 이동 옵션을 지정하지 않는다. */
    private fun move(temp: Path, target: Path) {
        Files.move(temp, target)
    }

    private fun scan(root: Path): Scan {
        val scan = Scan()
        val rootAttributes = attributesOrNull(root) ?: return scan
        if (!rootAttributes.isDirectory || rootAttributes.isOther || rootAttributes.isSymbolicLink) return scan

        val dates = dayDiscovery.discover(root).associateBy { it.toString() }
        for (path in sortedChildren(root)) {
            val attributes = attributesOrNull(path) ?: continue
            val name = path.fileName.toString()
            val date = dates[name]
            when {
                attributes.isSymbolicLink || attributes.isOther -> scan.links++
                attributes.isDirectory && name == "logs" -> scan.logs++
                attributes.isDirectory && date != null -> scanDay(path, date, scan)
                else -> scan.unknown++
            }
        }
        return scan
    }

    private fun scanDay(day: Path, date: LocalDate, scan: Scan) {
        scan.dates.add(date)
        val found = mutableSetOf<String>()
        for (path in sortedChildren(day)) {
            val attributes = attributesOrNull(path) ?: continue
            val name = path.fileName.toString()
            when {
                attributes.isSymbolicLink || attributes.isOther -> scan.links++
                attributes.isDirectory && name == "logs" -> scan.logs++
                name in legacyNames -> scan.legacy++
                attributes.isRegularFile && name in includedNames -> {
                    found.add(name)
                    scan.files.add(ScannedFile(path, "$date/$name", attributes))
                }
                else -> scan.unknown++
            }
        }
        scan.missingRequired.addAll(requiredNames.filterNot { it in found }.map { "$date/$it" })
    }

    private fun sortedChildren(path: Path): List<Path> =
        Files.newDirectoryStream(path).use { children -> children.sortedBy { it.fileName.toString() } }

    private fun attributes(path: Path): BasicFileAttributes =
        Files.readAttributes(path, BasicFileAttributes::class.java, NOFOLLOW_LINKS)

    private fun attributesOrNull(path: Path): BasicFileAttributes? = try {
        attributes(path)
    } catch (_: NoSuchFileException) {
        null
    }

    private fun writeZip(temp: Path, scan: Scan, projectId: ProjectId, createdAt: Instant): ExportManifestDto {
        val files = mutableListOf<ExportManifestFileDto>()
        val changed = mutableListOf<String>()
        ZipOutputStream(Files.newOutputStream(temp)).use { zip ->
            for (file in scan.files) {
                val bytes = try {
                    val day = attributes(file.path.parent)
                    val current = attributes(file.path)
                    if (!day.isDirectory || day.isOther || day.isSymbolicLink ||
                        !current.isRegularFile || current.isOther || current.isSymbolicLink
                    ) {
                        throw IOException("내보낼 파일의 유형이 바뀌었습니다. ${file.entry}")
                    }
                    Files.readAllBytes(file.path)
                } catch (_: NoSuchFileException) {
                    changed.add(file.entry)
                    continue
                }
                val after = attributesOrNull(file.path)
                if (after == null || after.size() != file.attributes.size() ||
                    after.lastModifiedTime() != file.attributes.lastModifiedTime()
                ) {
                    changed.add(file.entry)
                }

                val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
                    .joinToString(separator = "") { byte -> "%02x".format(byte) }
                files.add(ExportManifestFileDto(file.entry, bytes.size.toLong(), hash))
                writeEntry(zip, file.entry, bytes)
            }

            val manifest = ExportManifestDto(
                schema = "hrns-workspace-export/1",
                createdAt = createdAt.toString(),
                projectId = projectId.value,
                scope = "daily files only; not a complete backup",
                files = files,
                missingRequired = scan.missingRequired,
                changedDuringExport = changed,
                excluded = ExportManifestExclusionsDto(scan.logs, scan.legacy, scan.unknown, scan.links),
            )
            writeEntry(zip, "HRNS_EXPORT_MANIFEST.json", json.encodeToString(ExportManifestDto.serializer(), manifest).toByteArray())
            return manifest
        }
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, bytes: ByteArray) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(bytes)
        zip.closeEntry()
    }

    private data class ScannedFile(val path: Path, val entry: String, val attributes: BasicFileAttributes)

    private class Scan {
        val dates = mutableListOf<LocalDate>()
        val files = mutableListOf<ScannedFile>()
        val missingRequired = mutableListOf<String>()
        var logs = 0
        var legacy = 0
        var unknown = 0
        var links = 0

        val excluded: WorkspaceExportExclusions
            get() = WorkspaceExportExclusions(logs, legacy, unknown, links)
    }

    private companion object {
        val requiredNames = listOf("DAILY_HANDOFF.md", "REQUEST_INBOX.md", "TODAY_STRATEGY.md", "WORKFLOW_STATE.json")
        val includedNames = (requiredNames + "REQUEST_STRUCTURED.md").toSet()
        val legacyNames = setOf("WORKDAY_STATE.json", "WORK_QUEUE.json")
    }
}

@Serializable
internal data class ExportManifestDto(
    val schema: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("project_id") val projectId: String,
    val scope: String,
    val files: List<ExportManifestFileDto>,
    @SerialName("missing_required") val missingRequired: List<String>,
    @SerialName("changed_during_export") val changedDuringExport: List<String>,
    val excluded: ExportManifestExclusionsDto,
)

@Serializable
internal data class ExportManifestFileDto(val path: String, val size: Long, val sha256: String)

@Serializable
internal data class ExportManifestExclusionsDto(val logs: Int, val legacy: Int, val unknown: Int, val links: Int)
