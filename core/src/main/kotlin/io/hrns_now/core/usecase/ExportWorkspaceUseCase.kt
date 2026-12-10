package io.hrns_now.core.usecase

import io.hrns_now.core.domain.model.LockState
import io.hrns_now.core.domain.model.ProjectId
import io.hrns_now.core.port.ProcessLockPort
import io.hrns_now.core.port.WorkspaceExportPort
import io.hrns_now.core.port.WorkspaceExportPreview
import io.hrns_now.core.port.WorkspaceExportResult
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate

/** Workspace 파일을 확인하고 활성 lock이 없을 때 내보낸다. */
class ExportWorkspaceUseCase(
    private val exporter: WorkspaceExportPort,
    private val processLock: ProcessLockPort,
    private val today: () -> LocalDate = LocalDate::now,
    private val clock: () -> Instant = Instant::now,
) {
    fun preview(projectWorkspaceRoot: Path): WorkspaceExportPreview? = exporter.preview(projectWorkspaceRoot)

    suspend fun invoke(projectId: ProjectId, projectWorkspaceRoot: Path, destination: Path): ExportWorkspaceOutcome {
        val preview = exporter.preview(projectWorkspaceRoot)
            ?: return ExportWorkspaceOutcome.Failed("작업공간을 읽을 수 없습니다.")
        if (preview.files.isEmpty()) return ExportWorkspaceOutcome.NothingToExport

        for (date in (preview.dates + today()).distinct()) {
            if (processLock.inspect(projectId, date)?.state == LockState.Active) {
                return ExportWorkspaceOutcome.Locked(date)
            }
        }

        return when (val result = exporter.export(projectId, projectWorkspaceRoot, destination, clock())) {
            is WorkspaceExportResult.Exported -> ExportWorkspaceOutcome.Exported(result)
            WorkspaceExportResult.DestinationExists -> ExportWorkspaceOutcome.DestinationExists
            WorkspaceExportResult.DestinationInsideWorkspace -> ExportWorkspaceOutcome.DestinationInsideWorkspace
            is WorkspaceExportResult.Failed -> ExportWorkspaceOutcome.Failed(result.reason)
        }
    }
}

sealed interface ExportWorkspaceOutcome {
    data class Exported(val result: WorkspaceExportResult.Exported) : ExportWorkspaceOutcome
    data class Locked(val date: LocalDate) : ExportWorkspaceOutcome
    data object NothingToExport : ExportWorkspaceOutcome
    data object DestinationExists : ExportWorkspaceOutcome
    data object DestinationInsideWorkspace : ExportWorkspaceOutcome
    data class Failed(val reason: String) : ExportWorkspaceOutcome
}
