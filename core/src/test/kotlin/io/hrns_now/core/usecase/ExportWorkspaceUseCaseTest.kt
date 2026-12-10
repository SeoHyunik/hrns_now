package io.hrns_now.core.usecase

import io.hrns_now.core.domain.model.HarnessCommandKind
import io.hrns_now.core.domain.model.LockHandle
import io.hrns_now.core.domain.model.LockPayload
import io.hrns_now.core.domain.model.LockState
import io.hrns_now.core.domain.model.ProjectId
import io.hrns_now.core.port.LockInspection
import io.hrns_now.core.port.ProcessLockPort
import io.hrns_now.core.port.WorkspaceExportExclusions
import io.hrns_now.core.port.WorkspaceExportFile
import io.hrns_now.core.port.WorkspaceExportPort
import io.hrns_now.core.port.WorkspaceExportPreview
import io.hrns_now.core.port.WorkspaceExportResult
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExportWorkspaceUseCaseTest {
    private val project = ProjectId("sample")
    private val root = Path.of("workspace")
    private val destination = Path.of("export.zip")
    private val date = LocalDate.of(2026, 7, 23)
    private val today = date.plusDays(1)
    private val createdAt = Instant.parse("2026-07-24T00:00:00Z")
    private val files = listOf(WorkspaceExportFile("$date/REQUEST_INBOX.md", 10))
    private val excluded = WorkspaceExportExclusions(0, 0, 0, 0)
    private val exported = WorkspaceExportResult.Exported(destination, files, emptyList(), emptyList(), excluded)
    private var preview: WorkspaceExportPreview? = WorkspaceExportPreview(listOf(date), files, emptyList(), excluded)
    private var result: WorkspaceExportResult = exported
    private val inspected = mutableListOf<LocalDate>()
    private val locks = mutableMapOf<LocalDate, LockState>()
    private val exportCalls = mutableListOf<Path>()

    private val exporter = object : WorkspaceExportPort {
        override fun preview(projectWorkspaceRoot: Path): WorkspaceExportPreview? {
            assertEquals(root, projectWorkspaceRoot)
            return preview
        }

        override fun export(projectId: ProjectId, projectWorkspaceRoot: Path, destination: Path, createdAt: Instant): WorkspaceExportResult {
            assertEquals(project, projectId)
            assertEquals(root, projectWorkspaceRoot)
            assertEquals(this@ExportWorkspaceUseCaseTest.createdAt, createdAt)
            exportCalls.add(destination)
            return result
        }
    }
    private val processLock = object : ProcessLockPort {
        override suspend fun acquire(projectId: ProjectId, date: LocalDate, commandKind: HarnessCommandKind) =
            error("lock을 획득하면 안 된다")
        override suspend fun heartbeat(handle: LockHandle) = error("lock을 갱신하면 안 된다")
        override suspend fun release(handle: LockHandle) = error("lock을 해제하면 안 된다")
        override suspend fun forceRelease(projectId: ProjectId, date: LocalDate) = error("lock을 강제 해제하면 안 된다")

        override suspend fun inspect(projectId: ProjectId, date: LocalDate): LockInspection? {
            assertEquals(project, projectId)
            inspected.add(date)
            val state = locks[date] ?: return null
            val payload = LockPayload(projectId, date, 1L, HarnessCommandKind.Doctor, createdAt, createdAt)
            return LockInspection(payload, state)
        }
    }
    private val useCase = ExportWorkspaceUseCase(exporter, processLock, { today }, { createdAt })

    @Test
    fun `활성 lock이 있으면 내보내지 않는다`() = runBlocking {
        locks[date] = LockState.Active
        assertEquals(ExportWorkspaceOutcome.Locked(date), useCase.invoke(project, root, destination))
        assertEquals(listOf(date), inspected)
        assertTrue(exportCalls.isEmpty())
    }

    @Test
    fun `오래된 lock은 내보내기를 막지 않는다`() = runBlocking {
        locks[date] = LockState.Stale
        assertEquals(ExportWorkspaceOutcome.Exported(exported), useCase.invoke(project, root, destination))
        assertEquals(listOf(date, today), inspected)
        assertEquals(listOf(destination), exportCalls)
    }

    @Test
    fun `내보낼 파일이 없으면 lock을 조회하지 않고 종료한다`() = runBlocking {
        preview = requireNotNull(preview).copy(files = emptyList())
        assertEquals(ExportWorkspaceOutcome.NothingToExport, useCase.invoke(project, root, destination))
        assertTrue(inspected.isEmpty())
        assertTrue(exportCalls.isEmpty())
    }

    @Test
    fun `미리보기를 읽을 수 없으면 lock 조회와 내보내기 없이 실패한다`() = runBlocking {
        preview = null
        assertEquals(
            ExportWorkspaceOutcome.Failed("작업공간을 읽을 수 없습니다."),
            useCase.invoke(project, root, destination),
        )
        assertTrue(inspected.isEmpty())
        assertTrue(exportCalls.isEmpty())
    }

    @Test
    fun `미리보기에 없는 오늘 날짜의 활성 lock도 내보내기를 막는다`() = runBlocking {
        locks[today] = LockState.Active
        assertEquals(ExportWorkspaceOutcome.Locked(today), useCase.invoke(project, root, destination))
        assertEquals(listOf(date, today), inspected)
        assertTrue(exportCalls.isEmpty())
    }

    @Test
    fun `대상이 이미 있다는 결과를 전달한다`() = runBlocking {
        result = WorkspaceExportResult.DestinationExists
        assertEquals(ExportWorkspaceOutcome.DestinationExists, useCase.invoke(project, root, destination))
        assertEquals(listOf(destination), exportCalls)
    }

    @Test
    fun `내보내기 실패 사유를 전달한다`() = runBlocking {
        result = WorkspaceExportResult.Failed("대상 폴더가 없습니다")
        assertEquals(ExportWorkspaceOutcome.Failed("대상 폴더가 없습니다"), useCase.invoke(project, root, destination))
        assertEquals(listOf(destination), exportCalls)
    }
}
