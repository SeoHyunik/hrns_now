package io.hrns_now.app.presentation.viewmodel

import io.hrns_now.app.presentation.model.HrnsUiEvent
import io.hrns_now.app.presentation.model.HrnsUiState
import io.hrns_now.app.presentation.model.RegistrationFeedback
import io.hrns_now.app.presentation.model.WorkspaceExportFeedback
import io.hrns_now.app.presentation.model.ProjectOnboardingOutcome
import io.hrns_now.app.presentation.model.NotificationTone
import io.hrns_now.core.config.PathProbeKind
import io.hrns_now.core.config.PathProbeResult
import io.hrns_now.core.config.PathProbeState
import io.hrns_now.core.config.RuntimeConfig
import io.hrns_now.core.config.WorkspaceConfig
import io.hrns_now.core.config.WorkspaceProbeSummary
import io.hrns_now.core.config.WorkspaceReadiness
import io.hrns_now.core.config.WorkspaceRoots
import io.hrns_now.core.domain.model.ArtifactReadinessState
import io.hrns_now.core.domain.model.ArtifactKind
import io.hrns_now.core.domain.model.ArtifactProbeResult
import io.hrns_now.core.domain.model.ArtifactProbeState
import io.hrns_now.core.domain.model.ArtifactRequirement
import io.hrns_now.core.domain.model.ArtifactsState
import io.hrns_now.core.domain.model.BridgeFileState
import io.hrns_now.core.domain.model.ClosureState
import io.hrns_now.core.domain.model.ContractVersion
import io.hrns_now.core.domain.model.ExecutionWrapper
import io.hrns_now.core.domain.model.ExecutionWrapperState
import io.hrns_now.core.domain.model.FileVersion
import io.hrns_now.core.domain.model.HarnessCommand
import io.hrns_now.core.domain.model.HarnessCommandKind
import io.hrns_now.core.domain.model.HarnessProject
import io.hrns_now.core.domain.model.KitVersion
import io.hrns_now.core.domain.model.KitVersionManifest
import io.hrns_now.core.domain.model.KitVersionReadResult
import io.hrns_now.core.domain.model.LockAcquireResult
import io.hrns_now.core.domain.model.LockHandle
import io.hrns_now.core.domain.model.LockPayload
import io.hrns_now.core.domain.model.LockReleaseResult
import io.hrns_now.core.domain.model.AppLocale
import io.hrns_now.core.domain.model.LockState
import io.hrns_now.core.domain.model.OpsValidationState
import io.hrns_now.core.domain.model.PathIssue
import io.hrns_now.core.domain.model.ProjectId
import io.hrns_now.core.domain.model.QueuePointer
import io.hrns_now.core.domain.model.QueueStatus
import io.hrns_now.core.domain.model.ReplanReason
import io.hrns_now.core.domain.model.RepositoryBridgeSummary
import io.hrns_now.core.domain.model.RequestEntryDraft
import io.hrns_now.core.domain.model.RequestEntryPriority
import io.hrns_now.core.domain.model.RequestEntrySource
import io.hrns_now.core.domain.model.RequestEntryType
import io.hrns_now.core.domain.model.RootPathCheck
import io.hrns_now.core.domain.model.RuntimeResolution
import io.hrns_now.core.domain.model.RuntimeSource
import io.hrns_now.core.domain.model.SchemaVersion
import io.hrns_now.core.domain.model.UiAction
import io.hrns_now.core.domain.model.WorkflowPhase
import io.hrns_now.core.domain.model.WorkflowQueue
import io.hrns_now.core.domain.model.WorkflowState
import io.hrns_now.core.domain.model.WorkflowStatus
import io.hrns_now.core.domain.model.WorkspaceArtifactSummary
import io.hrns_now.core.domain.model.WorkspaceDay
import io.hrns_now.core.domain.policy.ActionPolicy
import io.hrns_now.core.domain.policy.WorkspaceDaySelectionPolicy
import io.hrns_now.core.port.HarnessRunnerPort
import io.hrns_now.core.port.KitVersionManifestPort
import io.hrns_now.core.port.LoadedRequest
import io.hrns_now.core.port.LockInspection
import io.hrns_now.core.port.ProcessLockPort
import io.hrns_now.core.port.ProjectRegistryPort
import io.hrns_now.core.port.RepositoryBridgeProbePort
import io.hrns_now.core.port.RequestSaveResult
import io.hrns_now.core.port.RuntimeSourceResolverPort
import io.hrns_now.core.port.RequestWriterPort
import io.hrns_now.core.domain.model.RepositoryStatus
import io.hrns_now.core.port.GitStatusPort
import io.hrns_now.core.port.TodayStrategyReaderPort
import io.hrns_now.core.port.UiPreferencesPort
import io.hrns_now.core.port.WorkflowStatePort
import io.hrns_now.core.port.WorkspaceExportExclusions
import io.hrns_now.core.port.WorkspaceExportFile
import io.hrns_now.core.port.WorkspaceExportPort
import io.hrns_now.core.port.WorkspaceExportPreview
import io.hrns_now.core.port.WorkspaceExportResult
import io.hrns_now.core.result.HarnessDiagnosticContract
import io.hrns_now.core.result.HarnessOverallStatus
import io.hrns_now.core.result.ProcessRunResult
import io.hrns_now.core.result.RegistryLoadResult
import io.hrns_now.core.result.RegistrySaveResult
import io.hrns_now.core.result.StateReadResult
import io.hrns_now.core.usecase.ClearActiveProjectUseCase
import io.hrns_now.core.usecase.DeleteProjectUseCase
import io.hrns_now.core.usecase.ExecuteHarnessActionUseCase
import io.hrns_now.core.usecase.ExportWorkspaceUseCase
import io.hrns_now.core.usecase.HarnessCommandMapper
import io.hrns_now.core.usecase.LoadCockpitUseCase
import io.hrns_now.core.usecase.LoadProjectsUseCase
import io.hrns_now.core.usecase.OnboardProjectUseCase
import io.hrns_now.core.usecase.RegisterProjectCandidate
import io.hrns_now.core.usecase.RegisterProjectUseCase
import io.hrns_now.core.usecase.ResolveActiveProjectUseCase
import io.hrns_now.core.usecase.SaveRequestUseCase
import io.hrns_now.core.usecase.SelectProjectUseCase
import io.hrns_now.core.usecase.SelectWorkspaceDayUseCase
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    private val fixedInstant: Instant = Instant.parse("2026-06-26T12:00:00Z")

    private fun probeSummary(): WorkspaceProbeSummary {
        val notConfigured = { label: String, kind: PathProbeKind ->
            PathProbeResult(label, null, kind, PathProbeState.NotConfigured, "미설정")
        }
        return WorkspaceProbeSummary(
            kitRoot = notConfigured("KitRoot", PathProbeKind.Directory),
            workspaceRoot = PathProbeResult(
                "WorkspaceRoot",
                "S:\\workspace",
                PathProbeKind.Directory,
                PathProbeState.Exists,
                "읽기 가능",
            ),
            projectRoot = notConfigured("ProjectRoot", PathProbeKind.Directory),
            powerShellPath = notConfigured("PowerShell", PathProbeKind.Command),
            claudeCommand = notConfigured("Claude", PathProbeKind.Command),
        )
    }

    private fun readiness(): WorkspaceReadiness =
        WorkspaceReadiness("오프라인", "확인됨", "확인 필요", "테스트", "대기")

    /** Bootstrap 준비 완료 판정이 실제 daily required 4-file probe도 확인하는지 위한 fixture다. */
    private fun requiredDailyArtifactSummary(): WorkspaceArtifactSummary = WorkspaceArtifactSummary(
        listOf("REQUEST_INBOX.md", "TODAY_STRATEGY.md", "DAILY_HANDOFF.md", "WORKFLOW_STATE.json").map { name ->
            ArtifactProbeResult(
                label = name,
                path = "S:\\workspace\\2026-06-26\\$name",
                kind = ArtifactKind.File,
                requirement = ArtifactRequirement.Required,
                state = ArtifactProbeState.Exists,
                message = "exists",
            )
        },
    )

    private fun missingBridgeSummary(): RepositoryBridgeSummary = RepositoryBridgeSummary(
        settingsLocalJson = BridgeFileState.Missing,
        projectClaudeMd = BridgeFileState.Missing,
        toolsRunCycle = BridgeFileState.Missing,
    )

    private fun readyBridgeSummary(): RepositoryBridgeSummary = RepositoryBridgeSummary(
        settingsLocalJson = BridgeFileState.Ready,
        projectClaudeMd = BridgeFileState.Ready,
        toolsRunCycle = BridgeFileState.Ready,
    )
    private fun workspaceConfig(workspaceRoot: String? = "S:\\workspace"): WorkspaceConfig = WorkspaceConfig(
        workspaceName = null,
        profileName = "테스트",
        roots = WorkspaceRoots(kitRoot = null, workspaceRoot = workspaceRoot, projectRoot = null),
        runtime = RuntimeConfig(powerShellPath = null, claudeCommand = null, uiLanguage = "ko"),
    )

    private fun harnessProject(id: String, workspaceRoot: String): HarnessProject = HarnessProject(
        id = ProjectId(id),
        displayName = "project-$id",
        runtimeSource = RuntimeSource.ExternalKit(Path.of("S:\\kit-$id")),
        projectWorkspaceRoot = Path.of(workspaceRoot),
        repositoryRoot = Path.of("S:\\repo-$id"),
        profileId = "테스트",
        lastSelectedDate = null,
        lastDiagnosticsSummary = null,
        lastRunAt = null,
    )

    /**
     * `ExternalKit`은 그대로, `DefaultKit`는 고정된 fixture 경로로 항상 `Resolved`를
     * 반환하는 테스트 전용 resolver다 — 기존 `project.kitRoot` 직접 참조 테스트를 그대로 보존한다.
     */
    private fun identityRuntimeSourceResolver(
        internalRoot: Path = Path.of("S:\\internal-sdk-default"),
    ): RuntimeSourceResolverPort = RuntimeSourceResolverPort { source ->
        val root = when (source) {
            RuntimeSource.DefaultKit -> internalRoot
            is RuntimeSource.ExternalKit -> source.root
        }
        RuntimeResolution.Resolved(source, root)
    }

    private fun workflowState(projectName: String): WorkflowState = WorkflowState(
        schemaVersion = SchemaVersion(1, 0, "1.0"),
        date = LocalDate.of(2026, 6, 26),
        projectName = projectName,
        workspaceRoot = "S:\\workspace",
        repoRoot = "S:\\repo",
        profile = "테스트",
        requiredNextAction = null,
        phase = WorkflowPhase.PlanningRequired,
        status = WorkflowStatus.PlanningRequired,
        nextAction = null,
        executionWrapper = ExecutionWrapperState.None,
        stopReason = null,
        blockedReason = null,
        failedReason = null,
        humanActionRequired = false,
        executionCompleted = false,
        closureValidated = false,
        cleanHandoff = false,
        resumeFromStepId = null,
        authorizedTargetFile = null,
        artifacts = ArtifactsState(
            ArtifactReadinessState.Ready,
            ArtifactReadinessState.Ready,
            ArtifactReadinessState.Ready,
            ArtifactReadinessState.Ready,
        ),
        opsValidation = OpsValidationState(true, null, null),
        closure = ClosureState(false, false, null, null),
        currentSliceRaw = null,
        sliceQueueRaw = null,
        roleSlicedRaw = null,
        usageGuardRaw = null,
        queue = WorkflowQueue(QueueStatus.PlanningRequired, QueuePointer(null, null), null, null),
    )

    private fun supportedManifest(): KitVersionManifest = KitVersionManifest(
        kitVersion = KitVersion("2026.07.23"),
        stateSchemaVersion = ContractVersion(1, 0, "1.0"),
        uiContractVersion = ContractVersion(1, 0, "1.0"),
    )

    private fun requestIntakeState(projectName: String = "request"): WorkflowState =
        workflowState(projectName).copy(status = WorkflowStatus.RequestIntakePending)

    private fun stateForAllowedHarnessAction(action: UiAction): WorkflowState =
        when (action) {
            UiAction.BootstrapDay -> workflowState("bootstrap").copy(
                phase = WorkflowPhase.ClosureValidated,
                status = WorkflowStatus.ExecutionCompleted,
                executionCompleted = true,
                closureValidated = true,
                closure = ClosureState(isCleanHandoff = true, validated = true, validatedAt = null, validatorNotes = null),
            )
            UiAction.RunPlanning -> workflowState("planning").copy(status = WorkflowStatus.PlanningRequired)
            UiAction.RunReplan -> workflowState("replan").copy(status = WorkflowStatus.PlanningFailed)
            UiAction.RunCodeSlice -> executionReadyState(ExecutionWrapperState.Code, "code-target")
            UiAction.RunDocSlice -> executionReadyState(ExecutionWrapperState.Doc, "doc-target")
            UiAction.RunClosureValidation -> workflowState("closure-validation").copy(
                phase = WorkflowPhase.ExecutionCompleted,
                status = WorkflowStatus.ExecutionCompleted,
                executionCompleted = true,
            )
            else -> error("stateForAllowedHarnessAction에서 지원하지 않는 action이다: $action")
        }

    private fun executionReadyState(wrapper: ExecutionWrapperState, target: String): WorkflowState =
        workflowState("execution").copy(
            phase = WorkflowPhase.ExecutionReady,
            status = WorkflowStatus.ExecutionReady,
            executionWrapper = wrapper,
            authorizedTargetFile = "S:\\repo\\$target.md",
            queue = WorkflowQueue(QueueStatus.Active, QueuePointer("card-1", "slice-1"), null, null),
        )

    private fun validBoundary(raw: String?): RootPathCheck {
        val path = Path.of(requireNotNull(raw))
        return RootPathCheck.Valid(path, path)
    }

    private fun successfulDoctorResult(): ProcessRunResult.Completed = ProcessRunResult.Completed(
        exitCode = 0,
        contract = HarnessDiagnosticContract("1.0", HarnessOverallStatus.Ok, emptyList()),
        rawOutputSnippet = null,
        stdoutTruncated = false,
        stderrTruncated = false,
    )
    private class FakeStatePort(
        private val result: (callIndex: Int) -> StateReadResult,
    ) : WorkflowStatePort {
        val callCount = AtomicInteger(0)
        override fun read(day: WorkspaceDay): StateReadResult = result(callCount.incrementAndGet())
    }

    /** 인메모리 [UiPreferencesPort] 테스트 대역이다 — 실제 %APPDATA%를 건드리지 않는다. */
    private class FakeUiPreferencesPort(private var stored: AppLocale? = null) : UiPreferencesPort {
        val writeCalls = mutableListOf<AppLocale>()
        override fun readLocale(): AppLocale? = stored
        override fun writeLocale(locale: AppLocale) {
            writeCalls += locale
            stored = locale
        }
    }

    /** 항상 파일이 없는 것처럼 동작하는 [RequestWriterPort] 테스트 대역이다. */
    private class FakeRequestWriterPort : RequestWriterPort {
        override fun load(day: WorkspaceDay): LoadedRequest? = null
        override fun save(day: WorkspaceDay, content: String, expectedVersion: FileVersion): RequestSaveResult =
            RequestSaveResult.Failed("not configured")
    }

    /** 인메모리 [ProcessLockPort] 테스트 대역이다 — 기본은 항상 즉시 획득에 성공한다. */
    private class FakeProcessLockPort(
        private val clock: () -> Instant = Instant::now,
    ) : ProcessLockPort {
        private val locks = mutableMapOf<Pair<ProjectId, LocalDate>, LockPayload>()
        val acquireCalls = AtomicInteger(0)
        val heartbeatCalls = AtomicInteger(0)

        override suspend fun acquire(
            projectId: ProjectId,
            date: LocalDate,
            commandKind: HarnessCommandKind,
        ): LockAcquireResult {
            acquireCalls.incrementAndGet()
            val key = projectId to date
            val existing = locks[key]
            if (existing != null) return LockAcquireResult.Busy(existing)
            val now = clock()
            locks[key] = LockPayload(projectId, date, 4242L, commandKind, now, now)
            return LockAcquireResult.Acquired(LockHandle(projectId, date, 4242L, now))
        }

        override suspend fun heartbeat(handle: LockHandle): Boolean {
            heartbeatCalls.incrementAndGet()
            val key = handle.projectId to handle.date
            val existing = locks[key] ?: return false
            locks[key] = existing.copy(heartbeatAt = clock())
            return true
        }

        override suspend fun release(handle: LockHandle): LockReleaseResult {
            locks.remove(handle.projectId to handle.date)
            return LockReleaseResult.Released
        }

        override suspend fun inspect(projectId: ProjectId, date: LocalDate): LockInspection? {
            val payload = locks[projectId to date] ?: return null
            return LockInspection(payload, LockState.Active)
        }

        override suspend fun forceRelease(projectId: ProjectId, date: LocalDate): LockReleaseResult {
            locks.remove(projectId to date)
            return LockReleaseResult.Released
        }
    }

    /** 인메모리 [ProjectRegistryPort] 테스트 대역이다. */
    private class FakeProjectRegistryPort(
        initialProjects: List<HarnessProject> = emptyList(),
        initialActiveId: ProjectId? = null,
        private val recordThread: (() -> Unit)? = null,
        var saveResult: RegistrySaveResult = RegistrySaveResult.Success,
        var markActiveResult: RegistrySaveResult = RegistrySaveResult.Success,
        var deleteResult: RegistrySaveResult = RegistrySaveResult.Success,
    ) : ProjectRegistryPort {
        private val projects = linkedMapOf<ProjectId, HarnessProject>().apply {
            initialProjects.forEach { put(it.id, it) }
        }
        private var activeId: ProjectId? = initialActiveId

        override suspend fun findAll(): RegistryLoadResult {
            recordThread?.invoke()
            return RegistryLoadResult.Success(projects.values.toList(), activeId)
        }

        override suspend fun findById(id: ProjectId): HarnessProject? {
            recordThread?.invoke()
            return projects[id]
        }

        override suspend fun save(project: HarnessProject): RegistrySaveResult {
            recordThread?.invoke()
            if (saveResult == RegistrySaveResult.Success) projects[project.id] = project
            return saveResult
        }

        override suspend fun delete(id: ProjectId): RegistrySaveResult {
            recordThread?.invoke()
            if (deleteResult == RegistrySaveResult.Success) {
                projects.remove(id)
                if (activeId == id) activeId = null
            }
            return deleteResult
        }

        override suspend fun markActive(id: ProjectId): RegistrySaveResult {
            recordThread?.invoke()
            if (markActiveResult is RegistrySaveResult.Failed) return markActiveResult
            if (id !in projects) return RegistrySaveResult.Failed("not found: ${id.value}")
            activeId = id
            return RegistrySaveResult.Success
        }

        var clearActiveResult: RegistrySaveResult = RegistrySaveResult.Success

        override suspend fun clearActive(): RegistrySaveResult {
            recordThread?.invoke()
            if (clearActiveResult is RegistrySaveResult.Failed) return clearActiveResult
            activeId = null
            return RegistrySaveResult.Success
        }
    }
    private fun loadUseCase(
        statePort: WorkflowStatePort,
        recordThread: (() -> Unit)? = null,
        availableDates: List<LocalDate> = emptyList(),
        workspaceArtifactSummary: WorkspaceArtifactSummary = WorkspaceArtifactSummary(emptyList()),
    ): LoadCockpitUseCase = LoadCockpitUseCase(
        pathProbe = {
            recordThread?.invoke()
            probeSummary()
        },
        readinessProvider = { _, _ ->
            recordThread?.invoke()
            readiness()
        },
        artifactProbe = { _, _ ->
            recordThread?.invoke()
            workspaceArtifactSummary
        },
        dayDiscovery = {
            recordThread?.invoke()
            availableDates
        },
        daySelectionPolicy = WorkspaceDaySelectionPolicy(LocalDate.of(2026, 6, 26)),
        statePort = statePort,
    )

    private class FakeWorkspaceExportPort(
        var previewValue: WorkspaceExportPreview? = WorkspaceExportPreview(
            dates = listOf(LocalDate.of(2026, 6, 24), LocalDate.of(2026, 6, 25)),
            files = listOf(
                WorkspaceExportFile("2026-06-24/REQUEST_INBOX.md", 1024),
                WorkspaceExportFile("2026-06-25/WORKFLOW_STATE.json", 2048),
            ),
            missingRequired = listOf("2026-06-24/HANDOFF.md"),
            excluded = WorkspaceExportExclusions(1, 2, 3, 4),
        ),
        private val exportResult: WorkspaceExportResult? = null,
    ) : WorkspaceExportPort {
        val previewRoots = mutableListOf<Path>()
        val exportCalls = mutableListOf<Triple<ProjectId, Path, Path>>()

        override fun preview(projectWorkspaceRoot: Path): WorkspaceExportPreview? {
            previewRoots += listOf(projectWorkspaceRoot)
            return previewValue
        }

        override fun export(
            projectId: ProjectId,
            projectWorkspaceRoot: Path,
            destination: Path,
            createdAt: Instant,
        ): WorkspaceExportResult {
            exportCalls += Triple(projectId, projectWorkspaceRoot, destination)
            exportResult?.let { return it }
            val preview = checkNotNull(previewValue)
            return WorkspaceExportResult.Exported(
                destination = destination,
                files = preview.files,
                missingRequired = preview.missingRequired,
                changedDuringExport = listOf(preview.files.first().path),
                excluded = preview.excluded,
            )
        }
    }

    private fun newViewModel(
        statePort: WorkflowStatePort,
        dispatcher: CoroutineDispatcher,
        changeProbe: (WorkspaceDay) -> FileTime? = { null },
        pollIntervalMillis: Long = 3000L,
        registry: ProjectRegistryPort = FakeProjectRegistryPort(),
        availableDates: List<LocalDate> = emptyList(),
        workspaceArtifactSummary: WorkspaceArtifactSummary = WorkspaceArtifactSummary(emptyList()),
        boundaryResolver: (String?) -> RootPathCheck = { RootPathCheck.Invalid(PathIssue.NotProvided) },
        compatibilityPort: KitVersionManifestPort = KitVersionManifestPort { KitVersionReadResult.Missing },
        runtimeSourceResolver: RuntimeSourceResolverPort = identityRuntimeSourceResolver(),
        harnessRunner: HarnessRunnerPort = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
        processLock: ProcessLockPort = FakeProcessLockPort(clock = { fixedInstant }),
        bridgeProbe: RepositoryBridgeProbePort = RepositoryBridgeProbePort { missingBridgeSummary() },
        onboardProject: OnboardProjectUseCase = OnboardProjectUseCase(
            processLock = processLock,
            harnessRunner = harnessRunner,
            workflowState = statePort,
            bridgeProbe = bridgeProbe,
            artifactProbe = { _, _ -> workspaceArtifactSummary },
        ),
        requestWriter: RequestWriterPort = FakeRequestWriterPort(),
        todayStrategyReader: TodayStrategyReaderPort = TodayStrategyReaderPort { null },
        gitStatusPort: GitStatusPort = GitStatusPort { RepositoryStatus.Clean },
        uiPreferencesPort: UiPreferencesPort = FakeUiPreferencesPort(),
        workspaceExport: WorkspaceExportPort = FakeWorkspaceExportPort(),
    ): AppViewModel = AppViewModel(
        loadCockpit = loadUseCase(
            statePort,
            availableDates = availableDates,
            workspaceArtifactSummary = workspaceArtifactSummary,
        ),
        changeProbe = changeProbe,
        resolveActiveProject = ResolveActiveProjectUseCase(registry) { workspaceConfig() },
        loadProjects = LoadProjectsUseCase(registry),
        registerProject = RegisterProjectUseCase(
            pathResolver = boundaryResolver,
            runtimeSourceResolver = runtimeSourceResolver::resolve,
            registry = registry,
        ),
        selectProject = SelectProjectUseCase(registry),
        selectWorkspaceDay = SelectWorkspaceDayUseCase(registry),
        deleteProject = DeleteProjectUseCase(registry),
        clearActiveProject = ClearActiveProjectUseCase(registry),
        boundaryPathResolver = boundaryResolver,
        compatibilityPort = compatibilityPort,
        runtimeSourceResolver = runtimeSourceResolver,
        processLock = processLock,
        harnessRunner = harnessRunner,
        executeHarnessAction = ExecuteHarnessActionUseCase(
            actionPolicy = ActionPolicy(),
            commandMapper = HarnessCommandMapper(),
            processLock = processLock,
            harnessRunner = harnessRunner,
            workflowState = statePort,
        ),
        onboardProject = onboardProject,
        bridgeProbe = bridgeProbe,
        saveRequest = SaveRequestUseCase(requestWriter),
        todayStrategyReader = todayStrategyReader,
        gitStatusPort = gitStatusPort,
        uiPreferencesPort = uiPreferencesPort,
        ioDispatcher = dispatcher,
        pollIntervalMillis = pollIntervalMillis,
        clock = { fixedInstant },
        mainDispatcher = dispatcher,
        exportWorkspace = ExportWorkspaceUseCase(workspaceExport, processLock, clock = { fixedInstant }),
    )

    @Test
    fun `workspace export request without an active project is ignored`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val exporter = FakeWorkspaceExportPort()
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            workspaceExport = exporter,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            assertTrue(exporter.previewRoots.isEmpty())
            assertTrue(exporter.exportCalls.isEmpty())
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export shows the preview and suggested ZIP name`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort()
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()

            val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
            val preview = assertIs<WorkspaceExportFeedback.Preview>(ready.workspaceExport)
            val timestamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneId.systemDefault()).format(fixedInstant)
            assertEquals(
                WorkspaceExportFeedback.Preview(
                    projectId = project.id,
                    dateCount = 2,
                    fileCount = 2,
                    totalBytes = 3072L,
                    missingRequired = listOf("2026-06-24/HANDOFF.md"),
                    excluded = WorkspaceExportExclusions(1, 2, 3, 4),
                    suggestedFileName = "${project.id.value}-workspace-$timestamp.zip",
                ),
                preview,
            )
            assertEquals(listOf(project.projectWorkspaceRoot), exporter.previewRoots)
            assertTrue(exporter.exportCalls.isEmpty())
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export unreadable preview reports failure`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort(previewValue = null)
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            val notification = viewModel.notifications.value.single()
            assertEquals(NotificationTone.Failure, notification.tone)
            assertTrue(notification.message.contains("작업공간을 읽을 수 없습니다"))
            assertTrue(exporter.exportCalls.isEmpty())
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export empty preview reports an informational notification`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort()
        exporter.previewValue = exporter.previewValue?.copy(files = emptyList())
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            val notification = viewModel.notifications.value.single()
            assertEquals(NotificationTone.Info, notification.tone)
            assertTrue(notification.message.contains("내보낼 작업공간 파일이 없습니다"))
            assertTrue(exporter.exportCalls.isEmpty())
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export dismissal clears the preview`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort()
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()
            assertIs<WorkspaceExportFeedback.Preview>(assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportDismissed)
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            assertTrue(exporter.exportCalls.isEmpty())
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export confirmation without preview is ignored`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort()
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
        )
        try {
            runCurrent()
            val destination = Path.of("workspace.zip")
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportConfirmed(destination))
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            assertTrue(exporter.previewRoots.isEmpty())
            assertTrue(exporter.exportCalls.isEmpty())
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export confirms the selected destination and reports success`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort()
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()
            val destination = Path.of("workspace.zip")
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportConfirmed(destination))
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            assertEquals(listOf(Triple(project.id, project.projectWorkspaceRoot, destination)), exporter.exportCalls)
            val notification = viewModel.notifications.value.single()
            assertEquals(NotificationTone.Success, notification.tone)
            assertTrue(notification.message.contains(destination.toString()))
            assertTrue(notification.message.contains("파일 2개, 빠진 필수 파일 1개, 내보내는 중 변경 감지 1개"))
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export reports the locked date`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort()
        val date = LocalDate.of(2026, 6, 24)
        val lock = FakeProcessLockPort(clock = { fixedInstant })
        lock.acquire(project.id, date, HarnessCommandKind.Doctor)
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
            processLock = lock,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()
            val destination = Path.of("workspace.zip")
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportConfirmed(destination))
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            val notification = viewModel.notifications.value.single()
            assertEquals(NotificationTone.Failure, notification.tone)
            assertTrue(notification.message.contains("$date 작업공간이 잠겨"))
            assertTrue(exporter.exportCalls.isEmpty())
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export reports an existing destination`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort(exportResult = WorkspaceExportResult.DestinationExists)
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()
            val destination = Path.of("workspace.zip")
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportConfirmed(destination))
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            val notification = viewModel.notifications.value.single()
            assertEquals(NotificationTone.Failure, notification.tone)
            assertTrue(notification.message.contains("저장 위치에 파일이 이미 있습니다"))
            assertEquals(1, exporter.exportCalls.size)
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export reports the adapter failure reason`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort(exportResult = WorkspaceExportResult.Failed("write failed"))
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()
            val destination = Path.of("workspace.zip")
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportConfirmed(destination))
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            val notification = viewModel.notifications.value.single()
            assertEquals(NotificationTone.Failure, notification.tone)
            assertTrue(notification.message.contains("Workspace ZIP 내보내기 실패 (write failed)"))
            assertEquals(1, exporter.exportCalls.size)
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export ignores repeat requests and confirmations while exporting`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort()
        val inspectResult = CompletableDeferred<Unit>()
        val lock = object : ProcessLockPort by FakeProcessLockPort(clock = { fixedInstant }) {
            override suspend fun inspect(projectId: ProjectId, date: LocalDate): LockInspection? {
                if (date == LocalDate.of(2026, 6, 24)) inspectResult.await()
                return null
            }
        }
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
            processLock = lock,
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()
            val destination = Path.of("workspace.zip")
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportConfirmed(destination))
            runCurrent()
            assertEquals(WorkspaceExportFeedback.Exporting, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportConfirmed(Path.of("duplicate.zip")))
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()
            assertEquals(WorkspaceExportFeedback.Exporting, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            assertEquals(2, exporter.previewRoots.size)
            assertTrue(exporter.exportCalls.isEmpty())
            inspectResult.complete(Unit)
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            assertEquals(listOf(Triple(project.id, project.projectWorkspaceRoot, destination)), exporter.exportCalls)
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `workspace export request is ignored while Harness runs`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val exporter = FakeWorkspaceExportPort()
        val runnerResult = CompletableDeferred<ProcessRunResult>()
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            workspaceExport = exporter,
            harnessRunner = HarnessRunnerPort { _, _, _ -> runnerResult.await() },
        )
        try {
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
            runCurrent()
            assertTrue(assertIs<HrnsUiState.Ready>(viewModel.state.value).runStatus.isRunning)
            viewModel.onEvent(HrnsUiEvent.WorkspaceExportRequested)
            runCurrent()

            assertEquals(WorkspaceExportFeedback.Idle, assertIs<HrnsUiState.Ready>(viewModel.state.value).workspaceExport)
            assertTrue(exporter.previewRoots.isEmpty())
            assertTrue(exporter.exportCalls.isEmpty())
            runnerResult.complete(successfulDoctorResult())
            runCurrent()
        } finally {
            viewModel.dispose()
        }
    }

    @Test
    fun `초기 로딩은 IO dispatcher 경로를 거쳐 Ready 상태를 한 번 발행한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(statePort, dispatcher)

        assertEquals(HrnsUiState.Loading, viewModel.state.value)
        runCurrent()

        assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals(1, statePort.callCount.get())
        viewModel.dispose()
    }

    @Test
    fun `typed Refresh만 Reader를 다시 호출한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(statePort, dispatcher)
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
        runCurrent()
        assertEquals(1, statePort.callCount.get())

        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.Refresh))
        runCurrent()
        assertEquals(2, statePort.callCount.get())
        viewModel.dispose()
    }

    @Test
    fun `polling은 mtime이 바뀐 경우에만 다시 읽는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        var mtime = FileTime.fromMillis(0)
        val viewModel = newViewModel(statePort, dispatcher, changeProbe = { mtime }, pollIntervalMillis = 1000L)
        runCurrent()
        assertEquals(1, statePort.callCount.get())

        advanceTimeBy(1_500)
        runCurrent()
        assertEquals(1, statePort.callCount.get())

        mtime = FileTime.fromMillis(999)
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(2, statePort.callCount.get())
        viewModel.dispose()
    }

    @Test
    fun `polling job은 중복 생성되지 않고 dispose에서 취소된다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var counter = 0L
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(
            statePort,
            dispatcher,
            changeProbe = { FileTime.fromMillis(counter++) },
            pollIntervalMillis = 1000L,
        )
        runCurrent()

        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(6, statePort.callCount.get())

        viewModel.dispose()
        val countAtDispose = statePort.callCount.get()
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(countAtDispose, statePort.callCount.get())
    }

    @Test
    fun `production 실패 시 mock으로 대체하지 않고 오류 결과를 그대로 반영한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val statePort = FakeStatePort { StateReadResult.AccessDenied(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(statePort, dispatcher)
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(ready.cockpit.diagnostics != null)
        assertEquals("확인 불가", ready.cockpit.phaseLabel)
        viewModel.dispose()
    }

    @Test
    fun `파일 시스템 협력자는 모두 지정된 IO dispatcher에서 실행된다`() = runBlocking {
        val ioExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "cockpit-io") }
        val mainExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "cockpit-main") }
        val ioDispatcher = ioExecutor.asCoroutineDispatcher()
        val mainDispatcher = mainExecutor.asCoroutineDispatcher()
        val observedThreads = ConcurrentLinkedQueue<String>()
        fun recordThread() {
            observedThreads.add(Thread.currentThread().name)
        }
        val statePort = object : WorkflowStatePort {
            override fun read(day: WorkspaceDay): StateReadResult {
                recordThread()
                return StateReadResult.Missing(day.dayRoot.resolve("WORKFLOW_STATE.json"))
            }
        }
        val ioProject = harnessProject("io", "S:\\project-io")
        val registry = FakeProjectRegistryPort(
            initialProjects = listOf(ioProject),
            recordThread = ::recordThread,
        )
        val viewModel = AppViewModel(
            loadCockpit = loadUseCase(statePort, ::recordThread),
            changeProbe = {
                recordThread()
                null
            },
            resolveActiveProject = ResolveActiveProjectUseCase(registry) {
                recordThread()
                workspaceConfig()
            },
            loadProjects = LoadProjectsUseCase(registry),
            registerProject = RegisterProjectUseCase(
                pathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
                runtimeSourceResolver = { source ->
                    recordThread()
                    RuntimeResolution.Missing(source)
                },
                registry = registry,
            ),
            selectProject = SelectProjectUseCase(registry),
            selectWorkspaceDay = SelectWorkspaceDayUseCase(registry),
            deleteProject = DeleteProjectUseCase(registry),
            clearActiveProject = ClearActiveProjectUseCase(registry),
            boundaryPathResolver = {
                recordThread()
                RootPathCheck.Invalid(PathIssue.NotProvided)
            },
            compatibilityPort = {
                recordThread()
                KitVersionReadResult.Missing
            },
            runtimeSourceResolver = RuntimeSourceResolverPort { source ->
                recordThread()
                RuntimeResolution.Missing(source)
            },
            harnessRunner = HarnessRunnerPort { _, _, _ ->
                recordThread()
                ProcessRunResult.StartFailed("not configured")
            },
            processLock = object : ProcessLockPort {
                override suspend fun acquire(projectId: ProjectId, date: LocalDate, commandKind: HarnessCommandKind): LockAcquireResult {
                    recordThread()
                    return LockAcquireResult.Failed("not configured")
                }
                override suspend fun heartbeat(handle: LockHandle): Boolean {
                    recordThread()
                    return false
                }
                override suspend fun release(handle: LockHandle): LockReleaseResult {
                    recordThread()
                    return LockReleaseResult.Released
                }
                override suspend fun inspect(projectId: ProjectId, date: LocalDate): LockInspection? {
                    recordThread()
                    return null
                }
                override suspend fun forceRelease(projectId: ProjectId, date: LocalDate): LockReleaseResult {
                    recordThread()
                    return LockReleaseResult.Released
                }
            },
            executeHarnessAction = ExecuteHarnessActionUseCase(
                actionPolicy = ActionPolicy(),
                commandMapper = HarnessCommandMapper(),
                processLock = FakeProcessLockPort(clock = { fixedInstant }),
                harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
                workflowState = statePort,
            ),
            onboardProject = OnboardProjectUseCase(
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            workflowState = statePort,
            bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
            artifactProbe = { _, _ -> WorkspaceArtifactSummary(emptyList()) },
        ),
        bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
        saveRequest = SaveRequestUseCase(FakeRequestWriterPort()),
            todayStrategyReader = TodayStrategyReaderPort { null },
            gitStatusPort = GitStatusPort { RepositoryStatus.Clean },
            ioDispatcher = ioDispatcher,
            pollIntervalMillis = 60_000L,
            clock = { fixedInstant },
            mainDispatcher = mainDispatcher,
        )

        try {
            withTimeout(5_000) { viewModel.state.filterIsInstance<HrnsUiState.Ready>().first() }
            viewModel.onEvent(HrnsUiEvent.ProjectSelected(ioProject.id))
            withTimeout(5_000) {
                viewModel.state.filterIsInstance<HrnsUiState.Ready>()
                    .first { ready -> ready.registryProjects.singleOrNull()?.isActive == true }
            }
            assertTrue(observedThreads.isNotEmpty())
            assertTrue(observedThreads.all { it.startsWith("cockpit-io") }, observedThreads.joinToString())
        } finally {
            viewModel.dispose()
            ioDispatcher.close()
            mainDispatcher.close()
            ioExecutor.shutdownNow()
            mainExecutor.shutdownNow()
        }
    }

    @Test
    fun `늦게 끝난 이전 refresh가 최신 결과를 덮지 않는다`() = runBlocking {
        val ioExecutor = Executors.newFixedThreadPool(2) { runnable -> Thread(runnable, "race-io") }
        val mainExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "race-main") }
        val ioDispatcher = ioExecutor.asCoroutineDispatcher()
        val mainDispatcher = mainExecutor.asCoroutineDispatcher()
        val firstReadEntered = CountDownLatch(1)
        val releaseFirstRead = CountDownLatch(1)
        val firstReadCompleted = CountDownLatch(1)
        val readCount = AtomicInteger(0)
        val statePort = object : WorkflowStatePort {
            override fun read(day: WorkspaceDay): StateReadResult {
                val index = readCount.incrementAndGet()
                if (index == 1) {
                    firstReadEntered.countDown()
                    assertTrue(releaseFirstRead.await(5, TimeUnit.SECONDS))
                    firstReadCompleted.countDown()
                    return StateReadResult.Success(
                        workflowState("older-result"),
                        FileVersion(Instant.EPOCH, 1, "older"),
                    )
                }
                return StateReadResult.Success(
                    workflowState("latest-result"),
                    FileVersion(Instant.EPOCH, 2, "latest"),
                )
            }
        }
        val registry = FakeProjectRegistryPort()
        val viewModel = AppViewModel(
            loadCockpit = loadUseCase(statePort),
            changeProbe = { FileTime.fromMillis(1) },
            resolveActiveProject = ResolveActiveProjectUseCase(registry) { workspaceConfig() },
            loadProjects = LoadProjectsUseCase(registry),
            registerProject = RegisterProjectUseCase(
                pathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
                runtimeSourceResolver = identityRuntimeSourceResolver()::resolve,
                registry = registry,
            ),
            selectProject = SelectProjectUseCase(registry),
            selectWorkspaceDay = SelectWorkspaceDayUseCase(registry),
            deleteProject = DeleteProjectUseCase(registry),
            clearActiveProject = ClearActiveProjectUseCase(registry),
            boundaryPathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
            compatibilityPort = { KitVersionReadResult.Missing },
            runtimeSourceResolver = identityRuntimeSourceResolver(),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            executeHarnessAction = ExecuteHarnessActionUseCase(
                actionPolicy = ActionPolicy(),
                commandMapper = HarnessCommandMapper(),
                processLock = FakeProcessLockPort(clock = { fixedInstant }),
                harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
                workflowState = statePort,
            ),
            onboardProject = OnboardProjectUseCase(
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            workflowState = statePort,
            bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
            artifactProbe = { _, _ -> WorkspaceArtifactSummary(emptyList()) },
        ),
        bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
        saveRequest = SaveRequestUseCase(FakeRequestWriterPort()),
            todayStrategyReader = TodayStrategyReaderPort { null },
            gitStatusPort = GitStatusPort { RepositoryStatus.Clean },
            ioDispatcher = ioDispatcher,
            pollIntervalMillis = 60_000L,
            clock = { fixedInstant },
            mainDispatcher = mainDispatcher,
        )

        try {
            assertTrue(firstReadEntered.await(5, TimeUnit.SECONDS))
            viewModel.refresh()
            val latest = withTimeout(5_000) {
                viewModel.state.filterIsInstance<HrnsUiState.Ready>().first { it.cockpit.projectName == "latest-result" }
            }
            assertEquals("latest-result", latest.cockpit.projectName)

            releaseFirstRead.countDown()
            assertTrue(firstReadCompleted.await(5, TimeUnit.SECONDS))
            mainExecutor.submit {}.get(5, TimeUnit.SECONDS)
            val stillLatest = assertIs<HrnsUiState.Ready>(viewModel.state.value)
            assertEquals("latest-result", stillLatest.cockpit.projectName)
        } finally {
            releaseFirstRead.countDown()
            viewModel.dispose()
            ioDispatcher.close()
            mainDispatcher.close()
            ioExecutor.shutdownNow()
            mainExecutor.shutdownNow()
        }
    }

    @Test
    fun `프로젝트를 전환하면 새 프로젝트의 workspaceConfig로 State와 artifact를 같은 day에 다시 읽는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val seenStateRoots = mutableListOf<String>()
        val statePort = object : WorkflowStatePort {
            override fun read(day: WorkspaceDay): StateReadResult {
                seenStateRoots.add(day.projectWorkspaceRoot.toString())
                return StateReadResult.Missing(day.dayRoot.resolve("WORKFLOW_STATE.json"))
            }
        }
        val projectA = harnessProject("a", "S:\\project-a")
        val projectB = harnessProject("b", "S:\\project-b")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(projectA, projectB))
        val viewModel = newViewModel(statePort, dispatcher, registry = registry)
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.ProjectSelected(projectA.id))
        runCurrent()
        assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(seenStateRoots.last().contains("project-a"))

        viewModel.onEvent(HrnsUiEvent.ProjectSelected(projectB.id))
        runCurrent()
        assertTrue(seenStateRoots.last().contains("project-b"))

        viewModel.dispose()
    }

    @Test
    fun `프로젝트를 전환하면 새 프로젝트의 Kit root로 compatibility manifest를 다시 읽는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val seenKitRoots = mutableListOf<String>()
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val projectA = harnessProject("a", "S:\\project-a")
        val projectB = harnessProject("b", "S:\\project-b")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(projectA, projectB))
        val compatibilityPort = KitVersionManifestPort { kitRoot ->
            seenKitRoots.add(kitRoot.toString())
            KitVersionReadResult.Missing
        }
        val viewModel = newViewModel(
            statePort,
            dispatcher,
            registry = registry,
            compatibilityPort = compatibilityPort,
        )
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.ProjectSelected(projectA.id))
        runCurrent()
        assertTrue(seenKitRoots.last().contains("kit-a"))

        viewModel.onEvent(HrnsUiEvent.ProjectSelected(projectB.id))
        runCurrent()
        assertTrue(seenKitRoots.last().contains("kit-b"))

        viewModel.dispose()
    }

    @Test
    fun `프로젝트 전환 중 늦게 끝난 이전 프로젝트의 compatibility 읽기가 새 프로젝트 상태를 덮지 않는다`() = runBlocking {
        val ioExecutor = Executors.newFixedThreadPool(2) { runnable -> Thread(runnable, "compat-switch-io") }
        val mainExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "compat-switch-main") }
        val ioDispatcher = ioExecutor.asCoroutineDispatcher()
        val mainDispatcher = mainExecutor.asCoroutineDispatcher()

        val projectA = harnessProject("a", "S:\\project-a")
        val projectB = harnessProject("b", "S:\\project-b")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(projectA, projectB))

        val firstReadEntered = CountDownLatch(1)
        val releaseFirstRead = CountDownLatch(1)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val compatibilityPort = KitVersionManifestPort { kitRoot ->
            if (kitRoot.toString().contains("kit-a")) {
                firstReadEntered.countDown()
                assertTrue(releaseFirstRead.await(5, TimeUnit.SECONDS))
                KitVersionReadResult.Malformed("project-a-stale")
            } else {
                KitVersionReadResult.Missing
            }
        }

        val loadCockpit = LoadCockpitUseCase(
            pathProbe = { probeSummary() },
            readinessProvider = { _, _ -> readiness() },
            artifactProbe = { _, _ -> WorkspaceArtifactSummary(emptyList()) },
            dayDiscovery = { emptyList() },
            daySelectionPolicy = WorkspaceDaySelectionPolicy(LocalDate.of(2026, 6, 26)),
            statePort = statePort,
        )
        val viewModel = AppViewModel(
            loadCockpit = loadCockpit,
            changeProbe = { null },
            resolveActiveProject = ResolveActiveProjectUseCase(registry) { workspaceConfig() },
            loadProjects = LoadProjectsUseCase(registry),
            registerProject = RegisterProjectUseCase(
                pathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
                runtimeSourceResolver = identityRuntimeSourceResolver()::resolve,
                registry = registry,
            ),
            selectProject = SelectProjectUseCase(registry),
            selectWorkspaceDay = SelectWorkspaceDayUseCase(registry),
            deleteProject = DeleteProjectUseCase(registry),
            clearActiveProject = ClearActiveProjectUseCase(registry),
            boundaryPathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
            compatibilityPort = compatibilityPort,
            runtimeSourceResolver = identityRuntimeSourceResolver(),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            executeHarnessAction = ExecuteHarnessActionUseCase(
                actionPolicy = ActionPolicy(),
                commandMapper = HarnessCommandMapper(),
                processLock = FakeProcessLockPort(clock = { fixedInstant }),
                harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
                workflowState = statePort,
            ),
            onboardProject = OnboardProjectUseCase(
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            workflowState = statePort,
            bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
            artifactProbe = { _, _ -> WorkspaceArtifactSummary(emptyList()) },
        ),
        bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
        saveRequest = SaveRequestUseCase(FakeRequestWriterPort()),
            todayStrategyReader = TodayStrategyReaderPort { null },
            gitStatusPort = GitStatusPort { RepositoryStatus.Clean },
            ioDispatcher = ioDispatcher,
            pollIntervalMillis = 60_000L,
            clock = { fixedInstant },
            mainDispatcher = mainDispatcher,
        )

        try {
            withTimeout(5_000) { viewModel.state.filterIsInstance<HrnsUiState.Ready>().first() }

            viewModel.onEvent(HrnsUiEvent.ProjectSelected(projectA.id))
            assertTrue(firstReadEntered.await(5, TimeUnit.SECONDS))

            viewModel.onEvent(HrnsUiEvent.ProjectSelected(projectB.id))
            val readyB = withTimeout(5_000) {
                viewModel.state.filterIsInstance<HrnsUiState.Ready>()
                    .first { ready -> ready.registryProjects.firstOrNull { it.isActive }?.id == projectB.id }
            }
            // project-b의 compatibility 결과(Missing)만 반영되어야 하고, 아직 도착하지 않은
            // project-a의 malformed 사유는 나타나면 안 된다.
            assertTrue(requireNotNull(readyB.cockpit.compatibilityDiagnostics).whatHappened.contains("파일이 없어"))
            assertFalse(readyB.cockpit.compatibilityDiagnostics.whatHappened.contains("project-a-stale"))

            releaseFirstRead.countDown()
            mainExecutor.submit {}.get(5, TimeUnit.SECONDS)
            val stillB = assertIs<HrnsUiState.Ready>(viewModel.state.value)
            assertTrue(requireNotNull(stillB.cockpit.compatibilityDiagnostics).whatHappened.contains("파일이 없어"))
            assertFalse(stillB.cockpit.compatibilityDiagnostics.whatHappened.contains("project-a-stale"))
            assertTrue(stillB.registryProjects.firstOrNull { it.isActive }?.id == projectB.id)
        } finally {
            releaseFirstRead.countDown()
            viewModel.dispose()
            ioDispatcher.close()
            mainDispatcher.close()
            ioExecutor.shutdownNow()
            mainExecutor.shutdownNow()
        }
    }

    @Test
    fun `프로젝트 전환 중 늦게 끝난 이전 프로젝트의 읽기가 새 프로젝트 상태를 덮지 않는다`() = runBlocking {
        val ioExecutor = Executors.newFixedThreadPool(2) { runnable -> Thread(runnable, "switch-io") }
        val mainExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "switch-main") }
        val ioDispatcher = ioExecutor.asCoroutineDispatcher()
        val mainDispatcher = mainExecutor.asCoroutineDispatcher()

        val projectA = harnessProject("a", "S:\\project-a")
        val projectB = harnessProject("b", "S:\\project-b")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(projectA, projectB))

        val firstReadEntered = CountDownLatch(1)
        val releaseFirstRead = CountDownLatch(1)
        val statePort = object : WorkflowStatePort {
            override fun read(day: WorkspaceDay): StateReadResult {
                val projectName = day.projectWorkspaceRoot.toString()
                if (projectName.contains("project-a")) {
                    firstReadEntered.countDown()
                    assertTrue(releaseFirstRead.await(5, TimeUnit.SECONDS))
                    return StateReadResult.Success(
                        workflowState("project-a-stale"),
                        FileVersion(Instant.EPOCH, 1, "a"),
                    )
                }
                return StateReadResult.Success(
                    workflowState("project-b-latest"),
                    FileVersion(Instant.EPOCH, 2, "b"),
                )
            }
        }

        val loadCockpit = LoadCockpitUseCase(
            pathProbe = { probeSummary() },
            readinessProvider = { _, _ -> readiness() },
            artifactProbe = { _, _ -> WorkspaceArtifactSummary(emptyList()) },
            dayDiscovery = { emptyList() },
            daySelectionPolicy = WorkspaceDaySelectionPolicy(LocalDate.of(2026, 6, 26)),
            statePort = statePort,
        )
        val viewModel = AppViewModel(
            loadCockpit = loadCockpit,
            changeProbe = { null },
            resolveActiveProject = ResolveActiveProjectUseCase(registry) { workspaceConfig() },
            loadProjects = LoadProjectsUseCase(registry),
            registerProject = RegisterProjectUseCase(
                pathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
                runtimeSourceResolver = identityRuntimeSourceResolver()::resolve,
                registry = registry,
            ),
            selectProject = SelectProjectUseCase(registry),
            selectWorkspaceDay = SelectWorkspaceDayUseCase(registry),
            deleteProject = DeleteProjectUseCase(registry),
            clearActiveProject = ClearActiveProjectUseCase(registry),
            boundaryPathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
            compatibilityPort = { KitVersionReadResult.Missing },
            runtimeSourceResolver = identityRuntimeSourceResolver(),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            executeHarnessAction = ExecuteHarnessActionUseCase(
                actionPolicy = ActionPolicy(),
                commandMapper = HarnessCommandMapper(),
                processLock = FakeProcessLockPort(clock = { fixedInstant }),
                harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
                workflowState = statePort,
            ),
            onboardProject = OnboardProjectUseCase(
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            workflowState = statePort,
            bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
            artifactProbe = { _, _ -> WorkspaceArtifactSummary(emptyList()) },
        ),
        bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
        saveRequest = SaveRequestUseCase(FakeRequestWriterPort()),
            todayStrategyReader = TodayStrategyReaderPort { null },
            gitStatusPort = GitStatusPort { RepositoryStatus.Clean },
            ioDispatcher = ioDispatcher,
            pollIntervalMillis = 60_000L,
            clock = { fixedInstant },
            mainDispatcher = mainDispatcher,
        )

        try {
            // 최초 진입(Registry에 마지막 선택 없음)은 project-a/b 어느 쪽도 아니므로 즉시 끝난다.
            withTimeout(5_000) { viewModel.state.filterIsInstance<HrnsUiState.Ready>().first() }

            viewModel.onEvent(HrnsUiEvent.ProjectSelected(projectA.id))
            assertTrue(firstReadEntered.await(5, TimeUnit.SECONDS))

            viewModel.onEvent(HrnsUiEvent.ProjectSelected(projectB.id))
            val readyB = withTimeout(5_000) {
                viewModel.state.filterIsInstance<HrnsUiState.Ready>()
                    .first { it.cockpit.projectName == "project-b-latest" }
            }
            assertEquals("project-b-latest", readyB.cockpit.projectName)

            releaseFirstRead.countDown()
            mainExecutor.submit {}.get(5, TimeUnit.SECONDS)
            val stillB = assertIs<HrnsUiState.Ready>(viewModel.state.value)
            assertEquals("project-b-latest", stillB.cockpit.projectName)
        } finally {
            releaseFirstRead.countDown()
            viewModel.dispose()
            ioDispatcher.close()
            mainDispatcher.close()
            ioExecutor.shutdownNow()
            mainExecutor.shutdownNow()
        }
    }

    @Test
    fun `프로젝트 등록 후 목록과 활성 선택이 즉시 갱신된다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val resolver: (String?) -> RootPathCheck = { raw ->
            if (raw == null) {
                RootPathCheck.Invalid(PathIssue.NotProvided)
            } else {
                val path = Path.of(raw)
                RootPathCheck.Valid(path, path)
            }
        }
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            boundaryResolver = resolver,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { _, _, _ -> successfulDoctorResult() },
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.ProjectRegistrationRequested(
                RegisterProjectCandidate(
                    displayName = "신규 프로젝트",
                    useDefaultKit = false,
                    kitRootRaw = "S:\\kit-new",
                    projectWorkspaceRootRaw = "S:\\workspace-new",
                    repositoryRootRaw = "S:\\repo-new",
                    profileId = "기본",
                ),
            ),
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals(1, ready.registryProjects.size)
        assertTrue(ready.registryProjects.single().isActive)
        assertEquals("신규 프로젝트", ready.activeProjectName)
        assertEquals("S:\\workspace-new", ready.workspaceConfig.roots.workspaceRoot)
        assertTrue(ready.registryMessage?.contains("Doctor·호환성 확인 후") == true)
        viewModel.dispose()
    }

    /** 등록만 원하면(prepareWorkspace=false) Bootstrap을 자동 실행하지 않는다. */
    @Test
    fun `등록만 하기(prepareWorkspace false)는 오늘 workspace를 준비하지 않는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val resolver: (String?) -> RootPathCheck = { raw ->
            if (raw == null) {
                RootPathCheck.Invalid(PathIssue.NotProvided)
            } else {
                val path = Path.of(raw)
                RootPathCheck.Valid(path, path)
            }
        }
        val executedKinds = mutableListOf<HarnessCommandKind>()
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            boundaryResolver = resolver,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { command, _, _ ->
                executedKinds.add(command.kind)
                successfulDoctorResult()
            },
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.ProjectRegistrationRequested(
                RegisterProjectCandidate(
                    displayName = "등록만",
                    useDefaultKit = false,
                    kitRootRaw = "S:\\kit-only",
                    projectWorkspaceRootRaw = "S:\\workspace-only",
                    repositoryRootRaw = "S:\\repo-only",
                    profileId = "기본",
                ),
                prepareWorkspace = false,
            ),
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        val feedback = assertIs<RegistrationFeedback.Success>(ready.registrationFeedback)
        assertEquals(ProjectOnboardingOutcome.NotAttempted, feedback.onboarding)
        assertEquals(listOf(HarnessCommandKind.Doctor), executedKinds)
        assertTrue(ready.registryProjects.single().isActive)
        viewModel.dispose()
    }

    /**
     * 등록+선택+context 재조회 뒤 ActionPolicy가 실제로 BootstrapDay를
     * 허용하면(Missing+오늘+boundary Valid+compatibility Supported+Idle) 자동으로 실행하고, 재조회한
     * State가 Success가 되면 Prepared로 표시한다.
     */
    @Test
    fun `진단 등록 및 오늘 작업공간 준비는 Bootstrap을 자동 실행하고 State가 Success가 되면 Prepared로 표시한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { callIndex ->
            if (callIndex <= 2) {
                StateReadResult.Missing(Path.of("WORKFLOW_STATE.json"))
            } else {
                StateReadResult.Success(workflowState("prepared"), FileVersion(fixedInstant, 10L, "hash"))
            }
        }
        val resolver: (String?) -> RootPathCheck = { raw ->
            if (raw == null) {
                RootPathCheck.Invalid(PathIssue.NotProvided)
            } else {
                val path = Path.of(raw)
                RootPathCheck.Valid(path, path)
            }
        }
        val executedKinds = mutableListOf<HarnessCommandKind>()
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            workspaceArtifactSummary = requiredDailyArtifactSummary(),
            bridgeProbe = RepositoryBridgeProbePort { readyBridgeSummary() },
            boundaryResolver = resolver,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { command, _, _ ->
                executedKinds.add(command.kind)
                successfulDoctorResult()
            },
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.ProjectRegistrationRequested(
                RegisterProjectCandidate(
                    displayName = "결합 흐름",
                    useDefaultKit = false,
                    kitRootRaw = "S:\\kit-combined",
                    projectWorkspaceRootRaw = "S:\\workspace-combined",
                    repositoryRootRaw = "S:\\repo-combined",
                    profileId = "기본",
                ),
                prepareWorkspace = true,
            ),
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        val feedback = assertIs<RegistrationFeedback.Success>(ready.registrationFeedback)
        assertEquals(ProjectOnboardingOutcome.Ready, feedback.onboarding)
        assertEquals(listOf(HarnessCommandKind.Doctor, HarnessCommandKind.OnboardProject, HarnessCommandKind.ValidateOps), executedKinds)
        assertTrue(ready.registryProjects.single().isActive)
        viewModel.dispose()
    }

    /**
     * Bootstrap 프로세스와 State 재조회가 성공해도 실제 filesystem probe의 required
     * 4-file이 완성되지 않았으면 준비 완료로 오인하지 않는다.
     */
    @Test
    fun `Bootstrap 후 State가 성공이어도 required 4-file이 빠지면 NotPrepared다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { callIndex ->
            if (callIndex <= 2) {
                StateReadResult.Missing(Path.of("WORKFLOW_STATE.json"))
            } else {
                StateReadResult.Success(workflowState("state-only"), FileVersion(fixedInstant, 10L, "hash"))
            }
        }
        val resolver: (String?) -> RootPathCheck = { raw ->
            if (raw == null) RootPathCheck.Invalid(PathIssue.NotProvided) else {
                val path = Path.of(raw)
                RootPathCheck.Valid(path, path)
            }
        }
        val executedKinds = mutableListOf<HarnessCommandKind>()
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            // 기본 fixture는 required file 0개다. State만 성공해도 prepared가 될 수 없어야 한다.
            boundaryResolver = resolver,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { command, _, _ ->
                executedKinds.add(command.kind)
                successfulDoctorResult()
            },
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.ProjectRegistrationRequested(
                RegisterProjectCandidate(
                    displayName = "표면 미완성",
                    useDefaultKit = false,
                    kitRootRaw = "S:\\kit-state-only",
                    projectWorkspaceRootRaw = "S:\\workspace-state-only",
                    repositoryRootRaw = "S:\\repo-state-only",
                    profileId = "기본",
                ),
            ),
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        val feedback = assertIs<RegistrationFeedback.Success>(ready.registrationFeedback)
        assertIs<ProjectOnboardingOutcome.Blocked>(feedback.onboarding)
        assertEquals(listOf(HarnessCommandKind.Doctor, HarnessCommandKind.OnboardProject, HarnessCommandKind.ValidateOps), executedKinds)
        assertTrue(ready.registryProjects.single().isActive)
        viewModel.dispose()
    }
    /**
     * stdout 성공 문구가 아니라 재조회한 State로 준비 성공을 판단한다 — 프로세스가
     * 완료를 보고해도 재조회한 State가 여전히 Missing이면 NotPrepared로 표시하고, 등록 자체는
     * Registry에 그대로 유지한다(롤백하지 않는다).
     */
    @Test
    fun `Bootstrap 프로세스가 완료돼도 재조회한 State가 Success가 아니면 NotPrepared이고 등록은 유지된다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val resolver: (String?) -> RootPathCheck = { raw ->
            if (raw == null) {
                RootPathCheck.Invalid(PathIssue.NotProvided)
            } else {
                val path = Path.of(raw)
                RootPathCheck.Valid(path, path)
            }
        }
        val executedKinds = mutableListOf<HarnessCommandKind>()
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            boundaryResolver = resolver,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { command, _, _ ->
                executedKinds.add(command.kind)
                successfulDoctorResult()
            },
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.ProjectRegistrationRequested(
                RegisterProjectCandidate(
                    displayName = "미확정 준비",
                    useDefaultKit = false,
                    kitRootRaw = "S:\\kit-unconfirmed",
                    projectWorkspaceRootRaw = "S:\\workspace-unconfirmed",
                    repositoryRootRaw = "S:\\repo-unconfirmed",
                    profileId = "기본",
                ),
            ),
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        val feedback = assertIs<RegistrationFeedback.Success>(ready.registrationFeedback)
        assertIs<ProjectOnboardingOutcome.Blocked>(feedback.onboarding)
        assertEquals(listOf(HarnessCommandKind.Doctor, HarnessCommandKind.OnboardProject, HarnessCommandKind.ValidateOps), executedKinds)
        assertEquals(1, ready.registryProjects.size)
        assertTrue(ready.registryProjects.single().isActive)
        // Bootstrap 실행 결과 알림에도 raw workspace 경로가 노출되지 않는다(typed notice만 사용).
        assertTrue(viewModel.notifications.value.none { it.message.contains("S:\\workspace-unconfirmed") })
        viewModel.dispose()
    }

    /** 해제는 활성 선택만 지우고 등록된 project entry는 그대로 남긴다. */
    @Test
    fun `프로젝트 해제는 활성 선택만 지우고 등록 목록은 보존한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\workspace-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(statePort = statePort, dispatcher = dispatcher, registry = registry)
        runCurrent()

        val before = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals("S:\\workspace-a", before.workspaceConfig.roots.workspaceRoot)
        assertTrue(before.registryProjects.single().isActive)

        viewModel.onEvent(HrnsUiEvent.ActiveProjectReleaseRequested)
        runCurrent()

        val after = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        // Registry가 비어 fallback으로 돌아간다 — "S:\\workspace"는 newViewModel의 environment
        // fallback config 기본값이다(workspaceConfig()). 여전히 활성이라고 거짓 표시하지 않는다.
        assertEquals("S:\\workspace", after.workspaceConfig.roots.workspaceRoot)
        assertEquals(1, after.registryProjects.size)
        assertFalse(after.registryProjects.single().isActive)
        viewModel.dispose()
    }

    @Test
    fun `활성 프로젝트가 없을 때 해제 요청은 아무 일도 하지 않는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(statePort = statePort, dispatcher = dispatcher, registry = registry)
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.ActiveProjectReleaseRequested)
        runCurrent()

        assertIs<HrnsUiState.Ready>(viewModel.state.value)
        viewModel.dispose()
    }

    @Test
    fun `useDefaultKit가 true고 SDK가 Missing이면 Registry에 저장하지 않고 사유를 보여준다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val resolver: (String?) -> RootPathCheck = { raw ->
            raw?.let(Path::of)?.let { path -> RootPathCheck.Valid(path, path) } ?: RootPathCheck.Invalid(PathIssue.NotProvided)
        }
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            boundaryResolver = resolver,
            runtimeSourceResolver = RuntimeSourceResolverPort { source -> RuntimeResolution.Missing(source) },
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.ProjectRegistrationRequested(
                RegisterProjectCandidate(
                    displayName = "내장 SDK 프로젝트",
                    useDefaultKit = true,
                    kitRootRaw = null,
                    projectWorkspaceRootRaw = "S:\\workspace-internal",
                    repositoryRootRaw = "S:\\repo-internal",
                    profileId = "기본",
                ),
            ),
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(ready.registryProjects.isEmpty())
        assertTrue(ready.registryMessage?.contains("등록할 수 없습니다") == true)
        viewModel.dispose()
    }

    @Test
    fun `useDefaultKit가 true고 SDK가 Resolved면 DefaultKit source로 등록된다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val resolver: (String?) -> RootPathCheck = { raw ->
            raw?.let(Path::of)?.let { path -> RootPathCheck.Valid(path, path) } ?: RootPathCheck.Invalid(PathIssue.NotProvided)
        }
        val internalRoot = Path.of("S:\\internal-sdk")
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            boundaryResolver = resolver,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { _, _, _ -> successfulDoctorResult() },
            runtimeSourceResolver = RuntimeSourceResolverPort { source -> RuntimeResolution.Resolved(source, internalRoot) },
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.ProjectRegistrationRequested(
                RegisterProjectCandidate(
                    displayName = "내장 SDK 프로젝트",
                    useDefaultKit = true,
                    kitRootRaw = null,
                    projectWorkspaceRootRaw = "S:\\workspace-internal",
                    repositoryRootRaw = "S:\\repo-internal",
                    profileId = "기본",
                ),
            ),
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals(1, ready.registryProjects.size)
        assertEquals("기본 Harness Kit", ready.cockpit.runtimeSourceLabel)
        viewModel.dispose()
    }

    @Test
    fun `활성 프로젝트의 runtime source가 Missing이면 compatibility가 아니라 runtimeSourceDiagnostics로 원인을 보여준다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("internal", "S:\\project-internal")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            runtimeSourceResolver = RuntimeSourceResolverPort { source -> RuntimeResolution.Missing(source) },
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(requireNotNull(ready.cockpit.runtimeSourceDiagnostics).whatHappened.isNotBlank())
        assertEquals(null, ready.cockpit.compatibilityDiagnostics)
        viewModel.dispose()
    }

    @Test
    fun `온보딩 Doctor 실패면 Registry에 프로젝트를 저장하지 않는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val resolver: (String?) -> RootPathCheck = { raw ->
            raw?.let(Path::of)?.let { path -> RootPathCheck.Valid(path, path) }
                ?: RootPathCheck.Invalid(PathIssue.NotProvided)
        }
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            boundaryResolver = resolver,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { _, _, _ ->
                ProcessRunResult.Completed(1, null, null, false, false)
            },
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.ProjectRegistrationRequested(
                RegisterProjectCandidate(
                    displayName = "실패 프로젝트",
                    useDefaultKit = false,
                    kitRootRaw = "S:\\kit-fail",
                    projectWorkspaceRootRaw = "S:\\workspace-fail",
                    repositoryRootRaw = "S:\\repo-fail",
                    profileId = "기본",
                ),
            ),
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(ready.registryProjects.isEmpty())
        assertTrue(ready.registryMessage?.contains("Registry를 저장하지 않았습니다") == true)
        viewModel.dispose()
    }
    @Test
    fun `프로젝트 삭제 저장 실패를 성공으로 표시하거나 목록에서 제거하지 않는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(
            initialProjects = listOf(project),
            initialActiveId = project.id,
            deleteResult = RegistrySaveResult.Failed("write denied"),
        )
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(statePort, dispatcher, registry = registry)
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.ProjectDeletionRequested(project.id))
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals(1, ready.registryProjects.size)
        assertTrue(ready.registryProjects.single().isActive)
        assertTrue(ready.registryMessage?.contains("삭제하지 못했습니다") == true)
        viewModel.dispose()
    }

    @Test
    fun `유효한 과거 날짜 선택은 같은 WorkspaceDay를 읽고 Registry metadata에 저장한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val today = LocalDate.of(2026, 6, 26)
        val past = LocalDate.of(2026, 6, 25)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(
            initialProjects = listOf(project),
            initialActiveId = project.id,
        )
        val readDates = mutableListOf<LocalDate>()
        val statePort = object : WorkflowStatePort {
            override fun read(day: WorkspaceDay): StateReadResult {
                readDates += day.date
                return StateReadResult.Missing(day.dayRoot.resolve("WORKFLOW_STATE.json"))
            }
        }
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            availableDates = listOf(past, today),
        )
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.WorkspaceDaySelected(past))
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals(past, readDates.last())
        assertTrue(ready.cockpit.isReadOnlyDay)
        assertEquals(past, ready.workspaceDays.single { it.isSelected }.date)
        val saved = assertIs<RegistryLoadResult.Success>(registry.findAll()).projects.single()
        assertEquals(past, saved.lastSelectedDate)
        viewModel.dispose()
    }

    /**
     * 오늘 폴더가 아직 없어 과거 날짜로 fallback된 화면에서 `OpenToday`는
     * 순수 navigation이 아니라 실제로 오늘 날짜를 선택해야 한다 — discovery 목록에 오늘이 없어도
     * 항상 허용된다(UI가 폴더를 만들지는 않는다).
     */
    @Test
    fun `오늘 폴더가 없어도 OpenToday action은 오늘 날짜를 선택하고 읽기 전용을 해제한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val today = LocalDate.of(2026, 6, 26)
        val past = LocalDate.of(2026, 6, 25)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(
            initialProjects = listOf(project),
            initialActiveId = project.id,
        )
        val readDates = mutableListOf<LocalDate>()
        val statePort = object : WorkflowStatePort {
            override fun read(day: WorkspaceDay): StateReadResult {
                readDates += day.date
                return StateReadResult.Missing(day.dayRoot.resolve("WORKFLOW_STATE.json"))
            }
        }
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            availableDates = listOf(past),
        )
        runCurrent()

        val fallback = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(fallback.cockpit.isReadOnlyDay)
        assertEquals(past, readDates.last())
        assertEquals(today, fallback.todayDate)

        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.OpenToday))
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertFalse(ready.cockpit.isReadOnlyDay)
        assertEquals(today, readDates.last())
        assertFalse(ready.registryMessage.orEmpty().contains("찾을 수 없습니다"))
        viewModel.dispose()
    }

    @Test
    fun `State mtime이 같아도 polling은 변경된 compatibility manifest를 반영한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(
            initialProjects = listOf(project),
            initialActiveId = project.id,
        )
        val statePort = FakeStatePort {
            StateReadResult.Success(
                workflowState("compatibility-poll"),
                FileVersion(Instant.EPOCH, 1, "same-state"),
            )
        }
        val supportedManifest = KitVersionManifest(
            kitVersion = KitVersion("2026.07.23"),
            stateSchemaVersion = ContractVersion(1, 0, "1.0"),
            uiContractVersion = ContractVersion(1, 0, "1.0"),
        )
        var compatibilityRead: KitVersionReadResult = KitVersionReadResult.Success(supportedManifest)
        val compatibilityReads = AtomicInteger(0)
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            changeProbe = { FileTime.fromMillis(1) },
            pollIntervalMillis = 100L,
            registry = registry,
            compatibilityPort = {
                compatibilityReads.incrementAndGet()
                compatibilityRead
            },
        )
        runCurrent()

        val supported = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals(null, supported.cockpit.compatibilityDiagnostics)
        assertEquals(1, statePort.callCount.get())

        compatibilityRead = KitVersionReadResult.Malformed("invalid_json")
        advanceTimeBy(101L)
        runCurrent()

        val malformed = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(requireNotNull(malformed.cockpit.compatibilityDiagnostics).whatHappened.contains("invalid_json"))
        assertEquals(2, statePort.callCount.get())
        assertTrue(compatibilityReads.get() >= 2)
        viewModel.dispose()
    }

    @Test
    fun `변경 없는 polling tick은 진행 중인 수동 refresh 결과를 무효화하지 않는다`() = runBlocking {
        val ioExecutor = Executors.newFixedThreadPool(2) { runnable -> Thread(runnable, "noop-poll-io") }
        val mainExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "noop-poll-main") }
        val ioDispatcher = ioExecutor.asCoroutineDispatcher()
        val mainDispatcher = mainExecutor.asCoroutineDispatcher()
        val manualReadEntered = CountDownLatch(1)
        val releaseManualRead = CountDownLatch(1)
        val noChangePollObserved = CountDownLatch(1)
        val readCount = AtomicInteger(0)
        val statePort = object : WorkflowStatePort {
            override fun read(day: WorkspaceDay): StateReadResult {
                return when (readCount.incrementAndGet()) {
                    1 -> StateReadResult.Success(
                        workflowState("initial"),
                        FileVersion(Instant.EPOCH, 1, "initial"),
                    )
                    2 -> {
                        manualReadEntered.countDown()
                        assertTrue(releaseManualRead.await(5, TimeUnit.SECONDS))
                        StateReadResult.Success(
                            workflowState("manual-refresh"),
                            FileVersion(Instant.EPOCH, 2, "manual"),
                        )
                    }
                    else -> error("변경 없는 poll은 Reader를 다시 호출하면 안 됩니다.")
                }
            }
        }
        val registry = FakeProjectRegistryPort()
        val viewModel = AppViewModel(
            loadCockpit = loadUseCase(statePort),
            changeProbe = {
                if (manualReadEntered.count == 0L) noChangePollObserved.countDown()
                FileTime.fromMillis(1)
            },
            resolveActiveProject = ResolveActiveProjectUseCase(registry) { workspaceConfig() },
            loadProjects = LoadProjectsUseCase(registry),
            registerProject = RegisterProjectUseCase(
                pathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
                runtimeSourceResolver = identityRuntimeSourceResolver()::resolve,
                registry = registry,
            ),
            selectProject = SelectProjectUseCase(registry),
            selectWorkspaceDay = SelectWorkspaceDayUseCase(registry),
            deleteProject = DeleteProjectUseCase(registry),
            clearActiveProject = ClearActiveProjectUseCase(registry),
            boundaryPathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
            compatibilityPort = { KitVersionReadResult.Missing },
            runtimeSourceResolver = identityRuntimeSourceResolver(),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            executeHarnessAction = ExecuteHarnessActionUseCase(
                actionPolicy = ActionPolicy(),
                commandMapper = HarnessCommandMapper(),
                processLock = FakeProcessLockPort(clock = { fixedInstant }),
                harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
                workflowState = statePort,
            ),
            onboardProject = OnboardProjectUseCase(
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            workflowState = statePort,
            bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
            artifactProbe = { _, _ -> WorkspaceArtifactSummary(emptyList()) },
        ),
        bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
        saveRequest = SaveRequestUseCase(FakeRequestWriterPort()),
            todayStrategyReader = TodayStrategyReaderPort { null },
            gitStatusPort = GitStatusPort { RepositoryStatus.Clean },
            ioDispatcher = ioDispatcher,
            pollIntervalMillis = 50L,
            clock = { fixedInstant },
            mainDispatcher = mainDispatcher,
        )

        try {
            withTimeout(5_000) {
                viewModel.state.filterIsInstance<HrnsUiState.Ready>()
                    .first { it.cockpit.projectName == "initial" }
            }
            viewModel.refresh()
            assertTrue(manualReadEntered.await(5, TimeUnit.SECONDS))
            assertTrue(noChangePollObserved.await(5, TimeUnit.SECONDS))
            releaseManualRead.countDown()

            val refreshed = withTimeout(5_000) {
                viewModel.state.filterIsInstance<HrnsUiState.Ready>()
                    .first { it.cockpit.projectName == "manual-refresh" }
            }
            assertEquals("manual-refresh", refreshed.cockpit.projectName)
            assertEquals(2, readCount.get())
        } finally {
            releaseManualRead.countDown()
            viewModel.dispose()
            ioDispatcher.close()
            mainDispatcher.close()
            ioExecutor.shutdownNow()
            mainExecutor.shutdownNow()
        }
    }

    @Test
    fun `Doctor 실행 중 중복 클릭은 harnessRunner를 한 번만 호출한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val executeCount = AtomicInteger(0)
        val runner = HarnessRunnerPort { _, _, _ ->
            executeCount.incrementAndGet()
            ProcessRunResult.Completed(0, null, null, false, false)
        }
        val viewModel = newViewModel(statePort, dispatcher, registry = registry, harnessRunner = runner)
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
        runCurrent()

        assertEquals(1, executeCount.get())
        viewModel.dispose()
    }

    @Test
    fun `환경 점검 실행 중 프로젝트 관리의 두 진단 action은 즉시 비활성화되고 완료 뒤 정책 상태로 돌아온다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val runnerResult = CompletableDeferred<ProcessRunResult>()
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            harnessRunner = HarnessRunnerPort { _, _, _ -> runnerResult.await() },
        )
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
        runCurrent()

        val running = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(running.runStatus.isRunning)
        assertFalse(running.setup.actions.first { it.action == UiAction.RunDoctor }.enabled)
        assertFalse(running.setup.actions.first { it.action == UiAction.RunOpsValidation }.enabled)

        runnerResult.complete(successfulDoctorResult())
        runCurrent()

        val completed = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertFalse(completed.runStatus.isRunning)
        assertTrue(completed.setup.actions.first { it.action == UiAction.RunDoctor }.enabled)
        assertTrue(completed.setup.actions.first { it.action == UiAction.RunOpsValidation }.enabled)
        viewModel.dispose()
    }

    @Test
    fun `실행이 끝나면 harnessRunner 결과와 별개로 State를 다시 읽는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val runner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.Completed(0, null, null, false, false) }
        val viewModel = newViewModel(statePort, dispatcher, registry = registry, harnessRunner = runner)
        runCurrent()
        val callsBeforeRun = statePort.callCount.get()

        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
        runCurrent()

        assertTrue(statePort.callCount.get() > callsBeforeRun)
        viewModel.dispose()
    }

    @Test
    fun `BootstrapDay RunPlanning RunReplan RunCodeSlice RunDocSlice는 각각 대응하는 typed command를 만든다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val capturedCommands = mutableListOf<HarnessCommand>()
        val runner = HarnessRunnerPort { command, _, _ ->
            capturedCommands.add(command)
            ProcessRunResult.Completed(0, null, null, false, false)
        }
        val actionsInOrder = listOf(
            UiAction.BootstrapDay,
            UiAction.RunPlanning,
            UiAction.RunReplan,
            UiAction.RunCodeSlice,
            UiAction.RunDocSlice,
            UiAction.RunClosureValidation,
        )

        for (action in actionsInOrder) {
            val statePort = FakeStatePort {
                StateReadResult.Success(stateForAllowedHarnessAction(action), FileVersion(fixedInstant, 1, action.toString()))
            }
            val viewModel = newViewModel(
                statePort,
                dispatcher,
                registry = registry,
                boundaryResolver = ::validBoundary,
                compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
                harnessRunner = runner,
            )
            runCurrent()
            viewModel.onEvent(HrnsUiEvent.ActionRequested(action))
            runCurrent()
            viewModel.dispose()
        }

        assertEquals(actionsInOrder.size, capturedCommands.size)
        assertIs<HarnessCommand.BootstrapDay>(capturedCommands[0])
        assertIs<HarnessCommand.RunPlanning>(capturedCommands[1])
        val replan = assertIs<HarnessCommand.RunReplan>(capturedCommands[2])
        assertEquals(ReplanReason.HumanRequestedReplan, replan.reason)
        val codeExecution = assertIs<HarnessCommand.RunExecution>(capturedCommands[3])
        assertEquals(ExecutionWrapper.Code, codeExecution.wrapper)
        val docExecution = assertIs<HarnessCommand.RunExecution>(capturedCommands[4])
        assertEquals(ExecutionWrapper.Doc, docExecution.wrapper)
        assertIs<HarnessCommand.ValidateClosure>(capturedCommands[5])
    }

    @Test
    fun `ActionPolicy가 RunClosureValidation을 허용해도 ClosurePolicy가 막으면 비활성화된다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val executions = AtomicInteger(0)
        // ActionPolicy 관점에서는 RunClosureValidation이 허용되는 상태이지만, ops validation을
        // 통과하지 못해 ClosurePolicy는 Blocked를 반환해야 한다 — 실행 성공(exit 0)과 closure
        // 허용은 별개의 신호임을 확인한다.
        val state = stateForAllowedHarnessAction(UiAction.RunClosureValidation)
            .copy(opsValidation = OpsValidationState(passed = false, validatedAt = null, notes = null))
        val statePort = FakeStatePort {
            StateReadResult.Success(state, FileVersion(fixedInstant, 1, "closure-blocked"))
        }
        val viewModel = newViewModel(
            statePort,
            dispatcher,
            registry = registry,
            boundaryResolver = ::validBoundary,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { _, _, _ ->
                executions.incrementAndGet()
                ProcessRunResult.Completed(0, null, null, false, false)
            },
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        val closureAction = (listOfNotNull(ready.cockpit.primaryAction) + ready.cockpit.allowedActions)
            .firstOrNull { it.action == UiAction.RunClosureValidation }
        assertEquals(false, closureAction?.enabled)

        // UI button이 disabled여도 stale/direct event가 들어올 수 있으므로 ViewModel 경계에서
        // ClosurePolicy를 다시 적용해야 한다.
        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunClosureValidation))
        runCurrent()
        assertEquals(0, executions.get())
        viewModel.dispose()
    }

    @Test
    fun `dirty repository의 closure 검증은 명시적 acknowledgement 없이는 실행되지 않는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val executions = AtomicInteger(0)
        val statePort = FakeStatePort {
            StateReadResult.Success(
                stateForAllowedHarnessAction(UiAction.RunClosureValidation),
                FileVersion(fixedInstant, 1, "closure-dirty-repository"),
            )
        }
        val viewModel = newViewModel(
            statePort,
            dispatcher,
            registry = registry,
            boundaryResolver = ::validBoundary,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            gitStatusPort = GitStatusPort { RepositoryStatus.Dirty(listOf("src/Foo.kt")) },
            harnessRunner = HarnessRunnerPort { _, _, _ ->
                executions.incrementAndGet()
                ProcessRunResult.Completed(0, null, null, false, false)
            },
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(ready.recovery.incompleteHandoffItems.isNotEmpty())
        assertEquals(false, ready.cockpit.allowedActions.first { it.action == UiAction.RunClosureValidation }.enabled)

        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunClosureValidation))
        runCurrent()
        assertEquals(0, executions.get())

        viewModel.onEvent(HrnsUiEvent.ClosureValidationRequested(incompleteHandoffAcknowledged = true))
        runCurrent()
        assertEquals(1, executions.get())
        viewModel.dispose()
    }

    @Test
    fun `다른 실행이 lock을 보유 중이면 새 Planning 실행은 harnessRunner를 호출하지 않는다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val statePort = FakeStatePort {
            StateReadResult.Success(stateForAllowedHarnessAction(UiAction.RunPlanning), FileVersion(fixedInstant, 1, "planning"))
        }
        val executeCount = AtomicInteger(0)
        val runner = HarnessRunnerPort { _, _, _ ->
            executeCount.incrementAndGet()
            ProcessRunResult.Completed(0, null, null, false, false)
        }
        val busyLock = FakeProcessLockPort(clock = { fixedInstant })
        // 이미 다른 소유자(Doctor 실행)가 이 날짜의 잠금을 보유한 상태를 만든다.
        runBlocking { busyLock.acquire(project.id, LocalDate.of(2026, 6, 26), HarnessCommandKind.Doctor) }

        val viewModel = newViewModel(
            statePort,
            dispatcher,
            registry = registry,
            boundaryResolver = ::validBoundary,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = runner,
            processLock = busyLock,
        )
        runCurrent()
        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunPlanning))
        runCurrent()

        assertEquals(0, executeCount.get())
        viewModel.dispose()
    }

    @Test
    fun `요청 저장은 REQUEST_INBOX만 쓰고 성공 notice를 보인다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val statePort = FakeStatePort {
            StateReadResult.Success(requestIntakeState(), FileVersion(fixedInstant, 1, "request"))
        }
        val savedContent = mutableListOf<String>()
        val requestWriter = object : RequestWriterPort {
            override fun load(day: WorkspaceDay): LoadedRequest =
                LoadedRequest("# REQUEST_INBOX\n\n## Current Day Entries\n", FileVersion(fixedInstant, 10, "hash"))

            override fun save(day: WorkspaceDay, content: String, expectedVersion: FileVersion): RequestSaveResult {
                savedContent.add(content)
                return RequestSaveResult.Saved
            }
        }
        val viewModel = newViewModel(
            statePort,
            dispatcher,
            registry = registry,
            boundaryResolver = ::validBoundary,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            requestWriter = requestWriter,
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.RequestEntrySubmitted(
                RequestEntryDraft(
                    title = "새 버그",
                    type = RequestEntryType.Bug,
                    source = RequestEntrySource.Human,
                    priority = RequestEntryPriority.High,
                    summary = "요약",
                    detail = "상세",
                    constraints = "",
                ),
            ),
        )
        runCurrent()

        assertEquals(1, savedContent.size)
        assertTrue(savedContent.single().contains("### 새 버그"))
        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals("요청을 저장했습니다.", ready.todayWork.requestInboxNotice)
        assertTrue(ready.todayWork.requestSaveSucceeded)
        viewModel.dispose()
    }

    @Test
    fun `요청 저장이 충돌하면 실패 문구 대신 충돌 안내를 보인다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val statePort = FakeStatePort {
            StateReadResult.Success(requestIntakeState(), FileVersion(fixedInstant, 1, "request"))
        }
        val requestWriter = object : RequestWriterPort {
            override fun load(day: WorkspaceDay): LoadedRequest =
                LoadedRequest("# REQUEST_INBOX\n", FileVersion(fixedInstant, 10, "hash"))

            override fun save(day: WorkspaceDay, content: String, expectedVersion: FileVersion): RequestSaveResult =
                RequestSaveResult.Conflict(FileVersion(fixedInstant, 99, "other-hash"))
        }
        val viewModel = newViewModel(
            statePort,
            dispatcher,
            registry = registry,
            boundaryResolver = ::validBoundary,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            requestWriter = requestWriter,
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.RequestEntrySubmitted(
                RequestEntryDraft(
                    title = "제목",
                    type = RequestEntryType.Idea,
                    source = RequestEntrySource.Human,
                    priority = RequestEntryPriority.Unknown,
                    summary = "요약",
                    detail = "",
                    constraints = "",
                ),
            ),
        )
        runCurrent()

        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals("다른 곳에서 파일이 변경되어 저장하지 못했습니다. 초안은 유지됩니다. 다시 시도하면 최신 내용을 다시 읽으며, 필요하면 REQUEST_INBOX.md를 확인해 수동 병합하세요.", ready.todayWork.requestInboxNotice)
        assertFalse(ready.todayWork.requestSaveSucceeded)
        viewModel.dispose()
    }

    @Test
    fun `실행 도중 프로젝트를 전환하면 늦게 끝난 실행 결과가 새 프로젝트 상태를 덮지 않는다`() = runBlocking {
        val ioExecutor = Executors.newFixedThreadPool(2) { runnable -> Thread(runnable, "run-switch-io") }
        val mainExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "run-switch-main") }
        val ioDispatcher = ioExecutor.asCoroutineDispatcher()
        val mainDispatcher = mainExecutor.asCoroutineDispatcher()

        val projectA = harnessProject("a", "S:\\project-a")
        val projectB = harnessProject("b", "S:\\project-b")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(projectA, projectB), initialActiveId = projectA.id)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }

        val runEntered = CountDownLatch(1)
        val releaseRun = CountDownLatch(1)
        val runner = HarnessRunnerPort { _, _, _ ->
            runEntered.countDown()
            assertTrue(releaseRun.await(5, TimeUnit.SECONDS))
            ProcessRunResult.Completed(0, null, "project-a-late-result", false, false)
        }

        val loadCockpit = LoadCockpitUseCase(
            pathProbe = { probeSummary() },
            readinessProvider = { _, _ -> readiness() },
            artifactProbe = { _, _ -> WorkspaceArtifactSummary(emptyList()) },
            dayDiscovery = { emptyList() },
            daySelectionPolicy = WorkspaceDaySelectionPolicy(LocalDate.of(2026, 6, 26)),
            statePort = statePort,
        )
        val viewModel = AppViewModel(
            loadCockpit = loadCockpit,
            changeProbe = { null },
            resolveActiveProject = ResolveActiveProjectUseCase(registry) { workspaceConfig() },
            loadProjects = LoadProjectsUseCase(registry),
            registerProject = RegisterProjectUseCase(
                pathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
                runtimeSourceResolver = identityRuntimeSourceResolver()::resolve,
                registry = registry,
            ),
            selectProject = SelectProjectUseCase(registry),
            selectWorkspaceDay = SelectWorkspaceDayUseCase(registry),
            deleteProject = DeleteProjectUseCase(registry),
            clearActiveProject = ClearActiveProjectUseCase(registry),
            boundaryPathResolver = { RootPathCheck.Invalid(PathIssue.NotProvided) },
            compatibilityPort = { KitVersionReadResult.Missing },
            runtimeSourceResolver = identityRuntimeSourceResolver(),
            harnessRunner = runner,
            processLock = FakeProcessLockPort(),
            executeHarnessAction = ExecuteHarnessActionUseCase(
                actionPolicy = ActionPolicy(),
                commandMapper = HarnessCommandMapper(),
                processLock = FakeProcessLockPort(),
                harnessRunner = runner,
                workflowState = statePort,
            ),
            onboardProject = OnboardProjectUseCase(
            processLock = FakeProcessLockPort(clock = { fixedInstant }),
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.StartFailed("not configured") },
            workflowState = statePort,
            bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
            artifactProbe = { _, _ -> WorkspaceArtifactSummary(emptyList()) },
        ),
        bridgeProbe = RepositoryBridgeProbePort { missingBridgeSummary() },
        saveRequest = SaveRequestUseCase(FakeRequestWriterPort()),
            todayStrategyReader = TodayStrategyReaderPort { null },
            gitStatusPort = GitStatusPort { RepositoryStatus.Clean },
            ioDispatcher = ioDispatcher,
            pollIntervalMillis = 60_000L,
            clock = { fixedInstant },
            mainDispatcher = mainDispatcher,
        )

        try {
            withTimeout(5_000) {
                viewModel.state.filterIsInstance<HrnsUiState.Ready>()
                    .first { ready -> ready.registryProjects.firstOrNull { it.isActive }?.id == projectA.id }
            }

            viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
            assertTrue(runEntered.await(5, TimeUnit.SECONDS))

            viewModel.onEvent(HrnsUiEvent.ProjectSelected(projectB.id))
            val readyB = withTimeout(5_000) {
                viewModel.state.filterIsInstance<HrnsUiState.Ready>()
                    .first { ready -> ready.registryProjects.firstOrNull { it.isActive }?.id == projectB.id }
            }
            assertTrue(readyB.runStatus.consoleLines.any { it.contains("대기") })

            releaseRun.countDown()
            mainExecutor.submit {}.get(5, TimeUnit.SECONDS)
            val stillB = assertIs<HrnsUiState.Ready>(viewModel.state.value)
            assertTrue(stillB.runStatus.consoleLines.any { it.contains("대기") })
            assertFalse(stillB.runStatus.consoleLines.any { it.contains("project-a-late-result") })
            assertTrue(stillB.registryProjects.firstOrNull { it.isActive }?.id == projectB.id)
        } finally {
            releaseRun.countDown()
            viewModel.dispose()
            ioDispatcher.close()
            mainDispatcher.close()
            ioExecutor.shutdownNow()
            mainExecutor.shutdownNow()
        }
    }
    @Test
    fun `UI 밖 State 변경은 새 Doctor 실행을 보류하고 새로고침 후에만 해제한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        var mtime = FileTime.fromMillis(0)
        val executions = AtomicInteger(0)
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            changeProbe = { mtime },
            pollIntervalMillis = 100L,
            registry = registry,
            harnessRunner = HarnessRunnerPort { _, _, _ ->
                executions.incrementAndGet()
                ProcessRunResult.Completed(0, null, null, false, false)
            },
        )
        runCurrent()

        mtime = FileTime.fromMillis(1)
        advanceTimeBy(101L)
        runCurrent()
        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
        runCurrent()

        val held = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertEquals(0, executions.get())
        assertTrue(held.runStatus.consoleLines.any { it.contains("외부 실행 가능성") })

        viewModel.refresh()
        runCurrent()
        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
        runCurrent()

        assertEquals(1, executions.get())
        viewModel.dispose()
    }
    @Test
    fun `CTA policy rejects a harness action even when a stale event is delivered`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val executions = AtomicInteger(0)
        val viewModel = newViewModel(
            statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) },
            dispatcher = dispatcher,
            registry = registry,
            harnessRunner = HarnessRunnerPort { _, _, _ ->
                executions.incrementAndGet()
                ProcessRunResult.Completed(0, null, null, false, false)
            },
        )
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunPlanning))
        runCurrent()

        assertEquals(0, executions.get())
        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(ready.runStatus.consoleLines.any { it.contains("허용되지 않은 실행") })
        viewModel.dispose()
    }

    @Test
    fun `past workspace day rejects a request event before the writer is called`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val today = LocalDate.of(2026, 6, 26)
        val past = LocalDate.of(2026, 6, 25)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val writerCalls = AtomicInteger(0)
        val writer = object : RequestWriterPort {
            override fun load(day: WorkspaceDay): LoadedRequest? {
                writerCalls.incrementAndGet()
                return null
            }

            override fun save(day: WorkspaceDay, content: String, expectedVersion: FileVersion): RequestSaveResult {
                writerCalls.incrementAndGet()
                return RequestSaveResult.Saved
            }
        }
        val viewModel = newViewModel(
            statePort = FakeStatePort {
                StateReadResult.Success(requestIntakeState(), FileVersion(fixedInstant, 1, "request"))
            },
            dispatcher = dispatcher,
            registry = registry,
            availableDates = listOf(past, today),
            boundaryResolver = ::validBoundary,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            requestWriter = writer,
        )
        runCurrent()
        viewModel.onEvent(HrnsUiEvent.WorkspaceDaySelected(past))
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.RequestEntrySubmitted(
                RequestEntryDraft("past", RequestEntryType.Bug, RequestEntrySource.Human, RequestEntryPriority.Low, "summary", "", ""),
            ),
        )
        runCurrent()

        assertEquals(0, writerCalls.get())
        val ready = assertIs<HrnsUiState.Ready>(viewModel.state.value)
        assertTrue(ready.cockpit.isReadOnlyDay)
        assertFalse(ready.todayWork.requestEditingEnabled)
        assertFalse(ready.todayWork.requestSaveSucceeded)
        viewModel.dispose()
    }
    @Test
    fun `past workspace day still allows the read-only Doctor diagnostic`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val today = LocalDate.of(2026, 6, 26)
        val past = LocalDate.of(2026, 6, 25)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val executions = AtomicInteger(0)
        val viewModel = newViewModel(
            statePort = FakeStatePort {
                StateReadResult.Success(requestIntakeState(), FileVersion(fixedInstant, 1, "request"))
            },
            dispatcher = dispatcher,
            registry = registry,
            availableDates = listOf(past, today),
            boundaryResolver = ::validBoundary,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { command, _, _ ->
                assertIs<HarnessCommand.Doctor>(command)
                executions.incrementAndGet()
                ProcessRunResult.Completed(0, null, null, false, false)
            },
        )
        runCurrent()
        viewModel.onEvent(HrnsUiEvent.WorkspaceDaySelected(past))
        runCurrent()

        viewModel.onEvent(HrnsUiEvent.ActionRequested(UiAction.RunDoctor))
        runCurrent()

        assertEquals(1, executions.get())
        viewModel.dispose()
    }

    /**
     * locale은 `UiPreferencesPort`에만 저장되고 `WORKFLOW_STATE.json`/Registry와
     * 무관하다. 저장된 값이 없으면 한국어로 fail-closed하고, 저장된 값이 있으면 그대로 복원한다.
     */
    @Test
    fun `저장된 locale이 없으면 한국어를 기본값으로 사용한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(statePort, dispatcher, uiPreferencesPort = FakeUiPreferencesPort(stored = null))
        runCurrent()

        assertEquals(AppLocale.Korean, viewModel.locale.value)
        viewModel.dispose()
    }

    @Test
    fun `저장된 locale이 있으면 시작 시 그대로 복원한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val viewModel = newViewModel(statePort, dispatcher, uiPreferencesPort = FakeUiPreferencesPort(stored = AppLocale.English))
        runCurrent()

        assertEquals(AppLocale.English, viewModel.locale.value)
        viewModel.dispose()
    }

    @Test
    fun `setLocale은 즉시 flow를 갱신하고 UiPreferencesPort에만 저장한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val preferences = FakeUiPreferencesPort(stored = null)
        val viewModel = newViewModel(statePort, dispatcher, uiPreferencesPort = preferences)
        runCurrent()

        viewModel.setLocale(AppLocale.English)

        assertEquals(AppLocale.English, viewModel.locale.value)
        runCurrent()
        assertEquals(listOf(AppLocale.English), preferences.writeCalls)
        viewModel.dispose()
    }

    /** 사용자가 결과를 기다린 등록 성공은 typed 알림으로 남는다. */
    @Test
    fun `프로젝트 등록 성공은 전역 알림함에 성공 알림을 남긴다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val registry = FakeProjectRegistryPort()
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        // 등록 전에는 활성 프로젝트가 없어 초기 loadOnce의 evaluateBoundary가 null 경로로도
        // 호출된다 — `::validBoundary`(항상 non-null 요구)는 여기서 쓸 수 없다.
        val resolver: (String?) -> RootPathCheck = { raw ->
            if (raw == null) {
                RootPathCheck.Invalid(PathIssue.NotProvided)
            } else {
                val path = Path.of(raw)
                RootPathCheck.Valid(path, path)
            }
        }
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            boundaryResolver = resolver,
            compatibilityPort = { KitVersionReadResult.Success(supportedManifest()) },
            harnessRunner = HarnessRunnerPort { _, _, _ -> ProcessRunResult.Completed(0, null, null, false, false) },
        )
        runCurrent()

        viewModel.onEvent(
            HrnsUiEvent.ProjectRegistrationRequested(
                RegisterProjectCandidate(
                    displayName = "새 프로젝트",
                    useDefaultKit = false,
                    kitRootRaw = "S:\\kit",
                    projectWorkspaceRootRaw = "S:\\workspace",
                    repositoryRootRaw = "S:\\repo",
                    profileId = "기본",
                ),
            ),
        )
        runCurrent()

        val notification = viewModel.notifications.value.firstOrNull { it.tone == NotificationTone.Success }
        assertEquals(true, notification?.message?.contains("새 프로젝트"))
        viewModel.dispose()
    }

    /**
     * locale은 assembler 단위테스트뿐 아니라 ViewModel이 실제로 조립하는
     * registryMessage/알림 문구에도 적용돼야 한다 — `currentLocale` 배선이 끝까지 이어지는지
     * end-to-end로 확인한다.
     */
    @Test
    fun `setLocale English 이후 프로젝트 선택 registryMessage와 알림이 영어로 조립된다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("a", "S:\\project-a")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = null)
        val statePort = FakeStatePort { StateReadResult.Missing(Path.of("WORKFLOW_STATE.json")) }
        val resolver: (String?) -> RootPathCheck = { raw ->
            if (raw == null) RootPathCheck.Invalid(PathIssue.NotProvided) else RootPathCheck.Valid(Path.of(raw), Path.of(raw))
        }
        val viewModel = newViewModel(statePort, dispatcher, registry = registry, boundaryResolver = resolver)
        runCurrent()

        viewModel.setLocale(AppLocale.English)
        runCurrent()
        viewModel.onEvent(HrnsUiEvent.ProjectSelected(project.id))
        runCurrent()

        val ready = viewModel.state.value as HrnsUiState.Ready
        assertEquals(true, ready.registryMessage?.contains("Selected project"))
        viewModel.dispose()
    }
    @Test
    fun `프로젝트 준비 CTA의 빠른 연속 클릭은 온보딩을 한 번만 실행한다`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val project = harnessProject("repair", "S:\\workspace-repair")
        val registry = FakeProjectRegistryPort(initialProjects = listOf(project), initialActiveId = project.id)
        val statePort = FakeStatePort { callIndex ->
            if (callIndex == 1) {
                StateReadResult.Missing(Path.of("WORKFLOW_STATE.json"))
            } else {
                StateReadResult.Success(workflowState("repaired"), FileVersion(fixedInstant, 10L, "hash"))
            }
        }
        val bridgeProbeCalls = AtomicInteger(0)
        val bridgeProbe = RepositoryBridgeProbePort {
            if (bridgeProbeCalls.incrementAndGet() == 1) missingBridgeSummary() else readyBridgeSummary()
        }
        val executedKinds = mutableListOf<HarnessCommandKind>()
        val viewModel = newViewModel(
            statePort = statePort,
            dispatcher = dispatcher,
            registry = registry,
            workspaceArtifactSummary = requiredDailyArtifactSummary(),
            bridgeProbe = bridgeProbe,
            harnessRunner = HarnessRunnerPort { command, _, _ ->
                executedKinds += command.kind
                successfulDoctorResult()
            },
        )
        runCurrent()

        assertTrue(assertIs<HrnsUiState.Ready>(viewModel.state.value).needsProjectPreparation)
        viewModel.onEvent(HrnsUiEvent.ProjectOnboardingRequested)
        viewModel.onEvent(HrnsUiEvent.ProjectOnboardingRequested)
        runCurrent()

        assertEquals(
            listOf(HarnessCommandKind.OnboardProject, HarnessCommandKind.ValidateOps),
            executedKinds,
        )
        assertFalse(assertIs<HrnsUiState.Ready>(viewModel.state.value).needsProjectPreparation)
        viewModel.dispose()
    }
}
