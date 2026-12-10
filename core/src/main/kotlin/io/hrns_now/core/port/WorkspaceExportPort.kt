package io.hrns_now.core.port

import io.hrns_now.core.domain.model.ProjectId
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate

data class WorkspaceExportFile(val path: String, val sizeBytes: Long)

data class WorkspaceExportExclusions(val logs: Int, val legacy: Int, val unknown: Int, val links: Int)

data class WorkspaceExportPreview(
    val dates: List<LocalDate>,
    val files: List<WorkspaceExportFile>,
    val missingRequired: List<String>,
    val excluded: WorkspaceExportExclusions,
) {
    val totalBytes: Long get() = files.sumOf { it.sizeBytes }
}

sealed interface WorkspaceExportResult {
    /**
     * [changedDuringExport]는 best-effort 탐지다. 스캔 시점과 읽은 직후의 크기·수정 시각이
     * 다르거나 읽는 중 사라진 파일만 담는다. 모든 동시 변경의 검출을 보장하지 않는다.
     */
    data class Exported(
        val destination: Path,
        val files: List<WorkspaceExportFile>,
        val missingRequired: List<String>,
        val changedDuringExport: List<String>,
        val excluded: WorkspaceExportExclusions,
    ) : WorkspaceExportResult

    data object DestinationExists : WorkspaceExportResult
    data object DestinationInsideWorkspace : WorkspaceExportResult
    data class Failed(val reason: String) : WorkspaceExportResult
}

/**
 * 프로젝트 Workspace의 날짜별 파일을 미리 보고 내보내는 계약이다.
 *
 * [WorkflowStatePort]와 마찬가지로 동기 파일 I/O만 다루며, 호출자(ViewModel)가 IO dispatcher
 * 안에서 호출할 책임을 진다.
 */
interface WorkspaceExportPort {
    /** root가 없거나 폴더가 아니면 빈 미리보기를 반환하며, 읽기에 실패하면 null을 반환한다. */
    fun preview(projectWorkspaceRoot: Path): WorkspaceExportPreview?

    fun export(
        projectId: ProjectId,
        projectWorkspaceRoot: Path,
        destination: Path,
        createdAt: Instant,
    ): WorkspaceExportResult
}
