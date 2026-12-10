package io.hrns_now.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.hrns_now.core.AppRoute
import io.hrns_now.core.config.PathProbeResult
import io.hrns_now.core.config.PathProbeState
import io.hrns_now.core.config.WorkspaceConfig
import io.hrns_now.core.config.WorkspaceProbeSummary
import io.hrns_now.core.config.WorkspaceReadiness
import io.hrns_now.app.presentation.mapper.displayLabel
import io.hrns_now.app.presentation.mapper.retryLabel
import io.hrns_now.app.presentation.mapper.toRetryAction
import io.hrns_now.app.presentation.model.CockpitActionItem
import io.hrns_now.app.presentation.model.CockpitDiagnostics
import io.hrns_now.app.presentation.model.CockpitProjection
import io.hrns_now.app.presentation.model.DevelopmentStrategyCardModel
import io.hrns_now.app.presentation.model.HrnsUiEvent
import io.hrns_now.app.presentation.model.RegistryProjectItem
import io.hrns_now.app.presentation.model.WorkspaceDayItem
import io.hrns_now.app.presentation.model.RecoveryProjection
import io.hrns_now.app.presentation.model.RegistrationFeedback
import io.hrns_now.app.presentation.model.WorkspaceExportFeedback
import io.hrns_now.app.presentation.model.RunStatusProjection
import io.hrns_now.app.presentation.model.SetupProjection
import io.hrns_now.app.presentation.model.TodayWorkProjection
import io.hrns_now.app.presentation.model.ProjectOnboardingOutcome
import io.hrns_now.core.domain.model.RequestEntryDraft
import io.hrns_now.core.domain.model.RequestEntryPriority
import io.hrns_now.core.domain.model.RequestEntrySource
import io.hrns_now.core.domain.model.RequestEntryType
import io.hrns_now.core.domain.model.UiAction
import io.hrns_now.core.domain.model.DEFAULT_HARNESS_PROFILE_ID
import io.hrns_now.core.usecase.RegisterProjectCandidate
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Path
import java.time.LocalDate

// ─────────────────────────────────────────────────────────────────────────────
// 라우터
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ScreenRoute(
    route: AppRoute,
    setupProjection: SetupProjection,
    workspaceConfig: WorkspaceConfig,
    workspaceProbeSummary: WorkspaceProbeSummary,
    cockpitProjection: CockpitProjection,
    todayWorkProjection: TodayWorkProjection,
    runStatusProjection: RunStatusProjection,
    recoveryProjection: RecoveryProjection,
    readiness: WorkspaceReadiness,
    onCockpitAction: (UiAction) -> Unit,
    registryProjects: List<RegistryProjectItem>,
    workspaceDays: List<WorkspaceDayItem>,
    todayDate: LocalDate,
    activeProjectName: String?,
    activeProjectSourceLabel: String,
    registryMessage: String?,
    registrationFeedback: RegistrationFeedback,
    workspaceExport: WorkspaceExportFeedback,
    needsProjectPreparation: Boolean,
    onUiEvent: (HrnsUiEvent) -> Unit,
) {
    when (route) {
        AppRoute.Setup -> SetupScreen(
            projection = setupProjection,
            workspaceConfig = workspaceConfig,
            workspaceProbeSummary = workspaceProbeSummary,
            readiness = readiness,
            registryProjects = registryProjects,
            workspaceDays = workspaceDays,
            todayDate = todayDate,
            registrationFeedback = registrationFeedback,
            workspaceExport = workspaceExport,
            selectedDayReadOnly = cockpitProjection.isReadOnlyDay,
            activeProjectSourceLabel = activeProjectSourceLabel,
            registryMessage = registryMessage,
            activeProjectName = activeProjectName,
            activeProjectProfileLabel = cockpitProjection.profileLabel,
            activeProjectIsStale = cockpitProjection.isStale,
            activeProjectRuntimeSourceLabel = cockpitProjection.runtimeSourceLabel,
            activeProjectRuntimeDiagnostics = cockpitProjection.runtimeSourceDiagnostics,
            needsProjectPreparation = needsProjectPreparation,
            runStatusProjection = runStatusProjection,
            onUiEvent = onUiEvent,
        )
        AppRoute.Cockpit -> CockpitScreen(cockpitProjection, onCockpitAction)
        AppRoute.Strategy -> StrategyScreen(todayWorkProjection, runStatusProjection, onUiEvent)
        AppRoute.Run -> RunScreen(runStatusProjection, onUiEvent)
        AppRoute.Recovery -> RecoveryScreen(recoveryProjection, onUiEvent)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 공용 헤더
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ScreenHero(
    eyebrow: String,
    title: String,
    subtitle: String,
    statusContent: (@Composable () -> Unit)? = null,
) {
    val colors = LocalHrnsColors.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(colors.accent, CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 1.6.sp,
                    fontSize = 11.sp,
                ),
                fontWeight = FontWeight.SemiBold,
                color = colors.accent,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 36.sp,
                // 과도한 negative tracking(-1.0sp)은 한글 음절 블록에서 글자가 겹쳐 보일 수
                // 있어 완만한 값을 사용한다.
                letterSpacing = (-0.3).sp,
                lineHeight = 42.sp,
            ),
            fontWeight = FontWeight.SemiBold,
            color = colors.primaryText,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
            ),
            color = colors.secondaryText,
        )
        if (statusContent != null) {
            Spacer(Modifier.height(2.dp))
            statusContent()
        }
    }
}

@Composable
private fun ScreenContainer(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        content()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Setup
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SetupScreen(
    projection: SetupProjection,
    workspaceConfig: WorkspaceConfig,
    workspaceProbeSummary: WorkspaceProbeSummary,
    readiness: WorkspaceReadiness? = null,
    registryProjects: List<RegistryProjectItem> = emptyList(),
    workspaceDays: List<WorkspaceDayItem> = emptyList(),
    todayDate: LocalDate = LocalDate.now(),
    registrationFeedback: RegistrationFeedback = RegistrationFeedback.Idle,
    workspaceExport: WorkspaceExportFeedback = WorkspaceExportFeedback.Idle,
    selectedDayReadOnly: Boolean = false,
    activeProjectSourceLabel: String = "",
    registryMessage: String? = null,
    activeProjectName: String? = null,
    activeProjectProfileLabel: String = "",
    activeProjectIsStale: Boolean = false,
    activeProjectRuntimeSourceLabel: String = "",
    activeProjectRuntimeDiagnostics: CockpitDiagnostics? = null,
    needsProjectPreparation: Boolean = false,
    runStatusProjection: RunStatusProjection? = null,
    onUiEvent: (HrnsUiEvent) -> Unit = {},
) {
    val colors = LocalHrnsColors.current
    val strings = appStrings(LocalAppLocale.current)

    ScreenContainer {
        ScreenHero(
            eyebrow = "01 · Project",
            title = projection.title,
            subtitle = projection.subtitle,
        )

        // 사용자가 화면을 열자마자 어느 프로젝트를 보고 있는지 알 수 있어야 한다.
        ActiveProjectSummaryCard(
            projectName = activeProjectName,
            workspaceExport = workspaceExport,
            profileLabel = activeProjectProfileLabel,
            isStale = activeProjectIsStale,
            runtimeSourceLabel = activeProjectRuntimeSourceLabel,
            runtimeSourceDiagnostics = activeProjectRuntimeDiagnostics,
            needsProjectPreparation = needsProjectPreparation,
            workspaceConfig = workspaceConfig,
            strings = strings,
            onUiEvent = onUiEvent,
        )

        projection.cards.forEach { card ->
            ProjectionInfoCard(card)
        }

        SectionCard(title = strings.setup.pathCheckTitle, eyebrow = "Path probe") {
            Column {
                val rows = listOf(
                    workspaceProbeSummary.kitRoot,
                    workspaceProbeSummary.workspaceRoot,
                    workspaceProbeSummary.projectRoot,
                    workspaceProbeSummary.powerShellPath,
                    workspaceProbeSummary.claudeCommand,
                )
                rows.forEachIndexed { index, row ->
                    PathProbeRow(row)
                    if (index < rows.size) {
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.borderSubtle),
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = strings.setup.screenLanguageLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            letterSpacing = (-0.1).sp,
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                    StatusChip(
                        text = workspaceConfig.runtime.uiLanguage,
                        tone = "accent",
                        showDot = false,
                    )
                }
            }
        }

        ProjectManagementSection(
            registryProjects = registryProjects,
            activeProjectSourceLabel = activeProjectSourceLabel,
            registryMessage = registryMessage,
            registrationFeedback = registrationFeedback,
            onUiEvent = onUiEvent,
            strings = strings,
        )

        WorkspaceDaySection(
            workspaceDays = workspaceDays,
            selectedDayReadOnly = selectedDayReadOnly,
            todayDate = todayDate,
            onUiEvent = onUiEvent,
            strings = strings,
        )

        SectionCard(title = strings.actionsSectionTitle, eyebrow = "Actions") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ActionButtonGroup(projection.actions, onAction = { action -> onUiEvent(HrnsUiEvent.ActionRequested(action)) })
                Text(
                    text = projection.note,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    ),
                    color = colors.tertiaryText,
                )
                runStatusProjection?.let { HarnessRunFeedback(it, onUiEvent, strings) }
            }
        }
    }

    if (workspaceExport is WorkspaceExportFeedback.Preview) {
        WorkspaceExportConfirmDialog(workspaceExport, strings, onUiEvent)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 활성 프로젝트 요약 — 이름·상태·핵심 경로를 화면 상단에서 즉시 식별한다
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ActiveProjectSummaryCard(
    projectName: String?,
    workspaceExport: WorkspaceExportFeedback,
    profileLabel: String,
    isStale: Boolean,
    runtimeSourceLabel: String,
    runtimeSourceDiagnostics: CockpitDiagnostics?,
    needsProjectPreparation: Boolean = false,
    workspaceConfig: WorkspaceConfig,
    strings: AppStrings,
    onUiEvent: (HrnsUiEvent) -> Unit = {},
) {
    val colors = LocalHrnsColors.current
    SectionCard(title = strings.setup.activeProjectTitle, eyebrow = "Active project") {
        if (projectName == null) {
            Text(
                text = strings.setup.noActiveProjectNotice,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = colors.tertiaryText,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = projectName,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, letterSpacing = (-0.2).sp),
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                    StatusChip(
                        text = if (isStale) strings.setup.staleLabel else strings.setup.okLabel,
                        tone = if (isStale) "warning" else "success",
                    )
                    Spacer(Modifier.width(8.dp))
                    if (needsProjectPreparation) {
                        // bridge/오늘 workspace 준비가 누락된 활성 프로젝트를 위한 단일 복구
                        // CTA다 — Health Check와 구분되고, 재등록을 요구하지 않는다.
                        HrnsActionButton(
                            text = strings.setup.prepareProjectButton,
                            enabled = true,
                            onClick = { onUiEvent(HrnsUiEvent.ProjectOnboardingRequested) },
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    // Registry의 활성 선택만 지우며 등록된 project entry는 보존한다.
                    HrnsActionButton(
                        text = strings.setup.releaseActiveProjectButton,
                        enabled = true,
                        onClick = { onUiEvent(HrnsUiEvent.ActiveProjectReleaseRequested) },
                    )
                    Spacer(Modifier.width(8.dp))
                    HrnsActionButton(
                        text = strings.setup.workspaceExportButton,
                        enabled = workspaceExport == WorkspaceExportFeedback.Idle,
                        onClick = { onUiEvent(HrnsUiEvent.WorkspaceExportRequested) },
                    )
                }
                if (workspaceExport == WorkspaceExportFeedback.Loading ||
                    workspaceExport == WorkspaceExportFeedback.Exporting
                ) {
                    Text(
                        text = strings.setup.workspaceExportProgress,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
                if (needsProjectPreparation) {
                    Text(
                        text = strings.setup.prepareProjectNeededNotice,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                        color = colors.danger,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = strings.setup.runtimeSourceRowLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        color = colors.tertiaryText,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    StatusChip(
                        text = if (runtimeSourceDiagnostics != null) {
                            "$runtimeSourceLabel · ${strings.setup.runtimeSourceProblemSuffix}"
                        } else {
                            runtimeSourceLabel
                        },
                        tone = if (runtimeSourceDiagnostics != null) "danger" else "success",
                        showDot = false,
                    )
                }
                runtimeSourceDiagnostics?.let { diagnostics ->
                    Text(
                        text = "${diagnostics.whatHappened} ${diagnostics.nextStep}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                        color = colors.danger,
                    )
                }
                KeyValueGrid(
                    rows = listOf(
                        strings.setup.profileLabel to profileLabel,
                        strings.setup.workspaceRootLabel to (workspaceConfig.roots.workspaceRoot ?: strings.setup.notConfiguredLabel),
                        strings.setup.repositoryRootLabel to (workspaceConfig.roots.projectRoot ?: strings.setup.notConfiguredLabel),
                    ),
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 프로젝트 관리 — 등록·전환·삭제는 modal에서, 기본 화면은 활성 프로젝트만 보여준다
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ProjectManagementSection(
    registryProjects: List<RegistryProjectItem>,
    activeProjectSourceLabel: String,
    registryMessage: String?,
    registrationFeedback: RegistrationFeedback,
    onUiEvent: (HrnsUiEvent) -> Unit,
    strings: AppStrings,
) {
    val colors = LocalHrnsColors.current
    var showManagementModal by remember { mutableStateOf(false) }

    // 등록 흐름 전체(오늘 workspace 준비 시도까지)가 끝나면 modal을 자동으로 닫는다 — 다음 등록
    // 시도를 위해 registrationFeedback은 ViewModel이 다음 요청 시작 시점에 다시 Running으로
    // 되돌린다. workspace 준비가 아직 진행 중(InProgress)이면 그 결과를 modal 안에서 계속
    // 보여줘야 하므로 닫지 않는다.
    LaunchedEffect(registrationFeedback) {
        val feedback = registrationFeedback
        if (feedback is RegistrationFeedback.Success &&
            feedback.onboarding !is ProjectOnboardingOutcome.InProgress
        ) {
            showManagementModal = false
        }
    }

    fun dismissManagementModal() {
        showManagementModal = false
        onUiEvent(HrnsUiEvent.RegistrationFeedbackDismissed)
    }

    SectionCard(
        title = strings.setup.projectManagementTitle,
        eyebrow = "Projects",
        trailing = {
            if (activeProjectSourceLabel.isNotBlank()) {
                StatusChip(text = "${strings.setup.selectionBasisPrefix} $activeProjectSourceLabel", tone = "accent", showDot = false)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            registryMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = colors.secondaryText,
                )
            }

            if (registryProjects.isEmpty()) {
                // 프로젝트가 전혀 없을 때만 등록 온보딩을 이 화면에 직접 보여준다 — modal이 아니다.
                Text(
                    text = strings.setup.noProjectsNotice,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = colors.tertiaryText,
                )
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.borderSubtle))
                ProjectRegistrationForm(onUiEvent = onUiEvent, registrationFeedback = registrationFeedback, strings = strings)
            } else {
                val active = registryProjects.firstOrNull { it.isActive }
                if (active != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = active.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, letterSpacing = (-0.1).sp),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryText,
                            modifier = Modifier.weight(1f),
                        )
                        StatusChip(text = strings.setup.activeLabel, tone = "success")
                    }
                } else {
                    Text(
                        text = strings.setup.noActiveProjectSelectNotice,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = colors.tertiaryText,
                    )
                }
                HrnsActionButton(
                    // 활성 프로젝트가 있으면 "새 프로젝트 등록"으로 표시해 이 버튼이 현재
                    // 활성 프로젝트를 비활성화로 숨기지 않는다는 것을 분명히 한다.
                    text = if (active != null) strings.setup.registerAnotherProjectButton else strings.setup.registerProjectButton,
                    primary = true,
                    enabled = true,
                    onClick = { showManagementModal = true },
                )
            }
        }
    }

    if (showManagementModal) {
        ModalDialog(title = strings.setup.projectManagementTitle, onDismissRequest = ::dismissManagementModal) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text(
                    text = strings.setup.registeredProjectsHeading,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    registryProjects.forEach { project -> ProjectRow(project = project, onUiEvent = onUiEvent, strings = strings) }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.borderSubtle))
                ProjectRegistrationForm(onUiEvent = onUiEvent, registrationFeedback = registrationFeedback, strings = strings)
            }
        }
    }
}

private const val WORKSPACE_DAY_PAGE_SIZE = 5

/**
 * 날짜를 한 번에 [WORKSPACE_DAY_PAGE_SIZE]개씩만 보여주고 이전/다음으로 탐색한다.
 * 오늘 날짜가 아직 daily directory 목록에 없어도 이 버튼으로 항상 선택할 수 있다 — 이 Composable은
 * 폴더나 4-file을 직접 만들지 않고 typed event만 올려 보낸다. 버튼 문구는
 * "날짜 선택"임을 분명히 하고, 실제 Bootstrap 실행처럼 보이지 않게 한다 — 그 CTA는 작업 계획
 * 화면 요구사항 카드에만 있다.
 */
@Composable
private fun WorkspaceDaySection(
    workspaceDays: List<WorkspaceDayItem>,
    selectedDayReadOnly: Boolean,
    todayDate: LocalDate,
    onUiEvent: (HrnsUiEvent) -> Unit,
    strings: AppStrings,
) {
    val colors = LocalHrnsColors.current
    val selectedIndex = workspaceDays.indexOfFirst { it.isSelected }
    var page by remember(workspaceDays.map { it.date }) {
        mutableStateOf(if (selectedIndex >= 0) selectedIndex / WORKSPACE_DAY_PAGE_SIZE else 0)
    }
    val pageCount = if (workspaceDays.isEmpty()) 1 else (workspaceDays.size + WORKSPACE_DAY_PAGE_SIZE - 1) / WORKSPACE_DAY_PAGE_SIZE
    val clampedPage = page.coerceIn(0, pageCount - 1)
    val pageItems = workspaceDays.drop(clampedPage * WORKSPACE_DAY_PAGE_SIZE).take(WORKSPACE_DAY_PAGE_SIZE)
    val todayListed = workspaceDays.any { it.date == todayDate }

    SectionCard(title = strings.setup.workspaceDaysTitle, eyebrow = "Workspace days") {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!todayListed) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.setup.todayPrefix} $todayDate",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, letterSpacing = (-0.1).sp),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryText,
                        )
                        Text(
                            text = strings.setup.todayNotStartedNotice,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.tertiaryText,
                        )
                    }
                    HrnsActionButton(
                        text = strings.setup.selectTodayDateButton,
                        primary = false,
                        enabled = true,
                        onClick = { onUiEvent(HrnsUiEvent.WorkspaceDaySelected(todayDate)) },
                    )
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.borderSubtle))
            }

            if (workspaceDays.isEmpty()) {
                Text(
                    text = strings.setup.noValidDayFoldersNotice,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = colors.tertiaryText,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pageItems.forEach { day ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = day.date.toString(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.5.sp,
                                ),
                                color = colors.primaryText,
                                modifier = Modifier.weight(1f),
                            )
                            if (day.isSelected && selectedDayReadOnly) {
                                StatusChip(text = strings.setup.readOnlyChip, tone = "muted")
                                Spacer(Modifier.width(8.dp))
                            }
                            if (day.isSelected) {
                                // 흐린 disabled 버튼 대신 고대비 chip으로 현재 선택을 명확히 표시한다.
                                StatusChip(text = strings.setup.selectedChip, tone = "accent")
                            } else {
                                HrnsActionButton(
                                    text = strings.setup.openButton,
                                    enabled = true,
                                    onClick = { onUiEvent(HrnsUiEvent.WorkspaceDaySelected(day.date)) },
                                )
                            }
                        }
                    }
                }

                if (pageCount > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HrnsActionButton(
                            text = strings.setup.previousButton,
                            enabled = clampedPage > 0,
                            onClick = { page = clampedPage - 1 },
                        )
                        Text(
                            text = "${clampedPage + 1} / $pageCount",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.tertiaryText,
                        )
                        HrnsActionButton(
                            text = strings.setup.nextButton,
                            enabled = clampedPage < pageCount - 1,
                            onClick = { page = clampedPage + 1 },
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun ProjectRow(project: RegistryProjectItem, onUiEvent: (HrnsUiEvent) -> Unit, strings: AppStrings) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Text(
                text = project.label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    letterSpacing = (-0.1).sp,
                ),
                fontWeight = FontWeight.SemiBold,
                color = LocalHrnsColors.current.primaryText,
            )
            Spacer(Modifier.width(8.dp))
            StatusChip(text = project.runtimeSourceLabel, tone = "muted", showDot = false)
            if (project.isActive) {
                Spacer(Modifier.width(8.dp))
                StatusChip(text = strings.setup.activeLabel, tone = "success")
            }
        }
        HrnsActionButton(
            text = strings.setup.selectButton,
            enabled = !project.isActive,
            onClick = { onUiEvent(HrnsUiEvent.ProjectSelected(project.id)) },
        )
        Spacer(Modifier.width(8.dp))
        HrnsActionButton(
            text = strings.setup.deleteButton,
            enabled = true,
            onClick = { onUiEvent(HrnsUiEvent.ProjectDeletionRequested(project.id)) },
        )
    }
}

/**
 * 표준 등록 흐름은 Kit 경로를 입력받지 않는다 — 기본은 `기본 Harness Kit`이고, `고급 설정`을
 * 명시적으로 펼쳤을 때만 `외부 Harness Kit 사용` 토글과 경로 입력이 나타난다.
 * runtime source 선택 자체가 typed `RegisterProjectCandidate.useDefaultKit`로만
 * 전달되며, 이 화면은 파일 존재 확인이나 경로 조립을 하지 않는다.
 */
@Composable
private fun ProjectRegistrationForm(
    onUiEvent: (HrnsUiEvent) -> Unit,
    registrationFeedback: RegistrationFeedback = RegistrationFeedback.Idle,
    strings: AppStrings,
) {
    var displayName by remember { mutableStateOf("") }
    var workspaceRoot by remember { mutableStateOf("") }
    var repositoryRoot by remember { mutableStateOf("") }
    // "기본"은 화면 문구일 뿐 Harness profile ID가 아니다. 명령 계약에는 live Kit의 실제
    // profile filename인 corp-default를 전달해야 한다.
    var profileId by remember { mutableStateOf(DEFAULT_HARNESS_PROFILE_ID) }
    var showAdvanced by remember { mutableStateOf(false) }
    var useExternalKit by remember { mutableStateOf(false) }
    var kitRoot by remember { mutableStateOf("") }
    val colors = LocalHrnsColors.current

    // 내장 SDK 실패 안내가 "고급 설정"을 열라고 하면 사용자가 직접 찾지 않아도 되게 펼쳐 준다.
    LaunchedEffect(registrationFeedback) {
        if (registrationFeedback is RegistrationFeedback.Failure && registrationFeedback.showAdvancedSettingsHint) {
            showAdvanced = true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = strings.setup.registrationFormTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
            fontWeight = FontWeight.SemiBold,
            color = colors.primaryText,
        )
        Text(
            text = strings.setup.registrationFormHint,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
            color = colors.tertiaryText,
        )
        LabeledTextField(label = strings.setup.displayNameLabel, value = displayName, onValueChange = { displayName = it })
        LabeledTextField(
            label = "Workspace root",
            value = workspaceRoot,
            onValueChange = { workspaceRoot = it },
            monospace = true,
        )
        LabeledTextField(
            label = "Repository root",
            value = repositoryRoot,
            onValueChange = { repositoryRoot = it },
            monospace = true,
        )
        LabeledTextField(label = "Profile", value = profileId, onValueChange = { profileId = it })

        HrnsActionButton(
            text = if (showAdvanced) strings.setup.hideAdvancedButton else strings.setup.showAdvancedButton,
            enabled = true,
            onClick = { showAdvanced = !showAdvanced },
        )
        if (showAdvanced) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = useExternalKit, onCheckedChange = { useExternalKit = it })
                    Text(
                        text = strings.setup.useExternalKitLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = colors.primaryText,
                    )
                }
                if (useExternalKit) {
                    LabeledTextField(label = "Kit root", value = kitRoot, onValueChange = { kitRoot = it }, monospace = true)
                }
            }
        }

        val candidate = RegisterProjectCandidate(
            displayName = displayName,
            useDefaultKit = !useExternalKit,
            kitRootRaw = if (useExternalKit) kitRoot else null,
            projectWorkspaceRootRaw = workspaceRoot,
            repositoryRootRaw = repositoryRoot,
            profileId = profileId,
        )
        val submissionInProgress = registrationFeedback is RegistrationFeedback.Running ||
            (registrationFeedback is RegistrationFeedback.Success &&
                registrationFeedback.onboarding is ProjectOnboardingOutcome.InProgress)
        val formValid = displayName.isNotBlank() && workspaceRoot.isNotBlank() &&
            repositoryRoot.isNotBlank() && profileId.isNotBlank() &&
            (!useExternalKit || kitRoot.isNotBlank())
        var showOnboardingConfirm by remember { mutableStateOf(false) }

        // 신규 프로젝트의 기본 primary 흐름은 등록에 이어 repository bridge/외부
        // workspace까지 준비하는 것이다(enter-project). 등록만 원하는 경우는 보조 행동으로
        // 별도 제공한다. primary는 실제로 무엇이 만들어지는지 보여주는 확인을 먼저 거친다.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HrnsActionButton(
                text = if (registrationFeedback is RegistrationFeedback.Running) {
                    strings.setup.diagnosingButton
                } else {
                    strings.setup.diagnoseRegisterAndPrepareButton
                },
                primary = true,
                enabled = !submissionInProgress && formValid,
                onClick = { showOnboardingConfirm = true },
            )
            HrnsActionButton(
                text = strings.setup.registerOnlyButton,
                primary = false,
                enabled = !submissionInProgress && formValid,
                onClick = {
                    onUiEvent(HrnsUiEvent.ProjectRegistrationRequested(candidate, prepareWorkspace = false))
                },
            )
        }

        if (showOnboardingConfirm) {
            OnboardingConfirmDialog(
                workspaceRoot = workspaceRoot,
                strings = strings,
                onDismiss = { showOnboardingConfirm = false },
                onConfirm = {
                    showOnboardingConfirm = false
                    onUiEvent(HrnsUiEvent.ProjectRegistrationRequested(candidate, prepareWorkspace = true))
                },
            )
        }

        RegistrationFeedbackRow(registrationFeedback, strings)
    }
}

/**
 * primary 등록 전 "무엇이 만들어지는지" 확인시킨다 — bridge 3종, external workspace
 * 경로, "기존 bridge는 덮어쓰지 않음"을 명시한다. 이 modal 자체는 아무 파일도 만들지 않는다 —
 * 확인 뒤 typed `HrnsUiEvent.ProjectRegistrationRequested(prepareWorkspace = true)`만 올린다.
 */
@Composable
private fun OnboardingConfirmDialog(
    workspaceRoot: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = LocalHrnsColors.current
    ModalDialog(title = strings.setup.onboardingConfirmTitle, onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = strings.setup.onboardingConfirmIntro,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = colors.secondaryText,
            )
            KeyValueGrid(
                rows = listOf(
                    strings.setup.onboardingConfirmBridgeLabel to strings.setup.onboardingConfirmBridgeFiles,
                    strings.setup.onboardingConfirmWorkspaceLabel to workspaceRoot,
                ),
            )
            Text(
                text = strings.setup.onboardingConfirmKeepExistingNote,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = colors.tertiaryText,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HrnsActionButton(
                    text = strings.setup.onboardingConfirmCancelButton,
                    primary = false,
                    enabled = true,
                    onClick = onDismiss,
                )
                HrnsActionButton(
                    text = strings.setup.onboardingConfirmProceedButton,
                    primary = true,
                    enabled = true,
                    onClick = onConfirm,
                )
            }
        }
    }
}

@Composable
private fun WorkspaceExportConfirmDialog(
    preview: WorkspaceExportFeedback.Preview,
    strings: AppStrings,
    onUiEvent: (HrnsUiEvent) -> Unit,
) {
    val colors = LocalHrnsColors.current
    val setup = strings.setup
    val dismiss = { onUiEvent(HrnsUiEvent.WorkspaceExportDismissed) }
    val missing = preview.missingRequired.take(5).toMutableList()
    if (preview.missingRequired.size > 5) {
        missing += setup.workspaceExportMore.format(preview.missingRequired.size - 5)
    }
    ModalDialog(title = setup.workspaceExportTitle, onDismissRequest = dismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            KeyValueGrid(
                rows = listOf(
                    setup.workspaceExportDates to preview.dateCount.toString(),
                    setup.workspaceExportFiles to preview.fileCount.toString(),
                    setup.workspaceExportSize to formatWorkspaceExportSize(preview.totalBytes),
                    setup.workspaceExportMissing to "${preview.missingRequired.size}" +
                        missing.joinToString(separator = "\n", prefix = if (missing.isEmpty()) "" else "\n"),
                    setup.workspaceExportExcluded to setup.workspaceExportExclusionCounts.format(
                        preview.excluded.logs, preview.excluded.legacy, preview.excluded.unknown, preview.excluded.links,
                    ),
                ),
            )
            Text(
                text = setup.workspaceExportShareNote,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = colors.secondaryText,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HrnsActionButton(
                    text = setup.workspaceExportCancel,
                    primary = false,
                    enabled = true,
                    onClick = dismiss,
                )
                HrnsActionButton(
                    text = setup.workspaceExportChooseDestination,
                    primary = true,
                    enabled = true,
                    onClick = {
                        val destination = chooseExportDestination(setup.workspaceExportSaveTitle, preview.suggestedFileName)
                        if (destination == null) {
                            dismiss()
                        } else {
                            onUiEvent(HrnsUiEvent.WorkspaceExportConfirmed(destination))
                        }
                    },
                )
            }
        }
    }
}

private fun formatWorkspaceExportSize(bytes: Long): String =
    if (bytes >= 1024 * 1024) "%.1f MB".format(bytes / (1024.0 * 1024)) else "%.1f KB".format(bytes / 1024.0)

private fun chooseExportDestination(title: String, fileName: String): Path? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.SAVE)
    try {
        dialog.file = fileName
        dialog.isVisible = true
        val file = dialog.file ?: return null
        val directory = dialog.directory ?: return null
        val zipName = if (file.endsWith(".zip", ignoreCase = true)) file else "$file.zip"
        return Path.of(directory, zipName)
    } finally {
        dialog.dispose()
    }
}

/**
 * 등록 결과를 modal/인라인 폼 안에서 직접 렌더링한다 — 부모 카드에만 남겨
 * 사용자가 놓치는 일이 없어야 한다는 요구를 그대로 반영한다.
 */
@Composable
private fun RegistrationFeedbackRow(feedback: RegistrationFeedback, strings: AppStrings) {
    val colors = LocalHrnsColors.current
    when (feedback) {
        RegistrationFeedback.Idle -> Unit

        RegistrationFeedback.Running -> Row(verticalAlignment = Alignment.CenterVertically) {
            InlineSpinner()
            Spacer(Modifier.width(10.dp))
            Text(
                text = strings.setup.registrationRunningNotice,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = colors.secondaryText,
            )
        }

        is RegistrationFeedback.Success -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusChip(text = strings.setup.registrationCompleteChip, tone = "success")
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${strings.setup.registeredNoticePrefix}${feedback.projectName}${strings.setup.registeredNoticeSuffix}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = colors.primaryText,
                )
            }
            // 등록 완료 사실과 프로젝트 준비(bridge/외부 workspace) 결과를 분리해서 보여준다.
            ProjectOnboardingRow(feedback.onboarding, strings)
        }

        is RegistrationFeedback.Failure -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusChip(text = strings.setup.registrationFailedChip, tone = "danger")
            }
            Text(
                text = feedback.whatHappened,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = colors.primaryText,
            )
            Text(
                text = feedback.nextStep,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                color = colors.secondaryText,
            )
        }
    }
}

/**
 * 등록 직후(또는 "프로젝트 준비" 재시도) 온보딩 결과를 등록 성공 사실과 분리해서 보여준다.
 * [ProjectOnboardingOutcome.Blocked.reasonText]는 이미 typed 값에서 조립된
 * 안전한 문구다.
 */
@Composable
private fun ProjectOnboardingRow(outcome: ProjectOnboardingOutcome, strings: AppStrings) {
    val colors = LocalHrnsColors.current
    when (outcome) {
        ProjectOnboardingOutcome.NotAttempted -> Unit

        ProjectOnboardingOutcome.InProgress -> Row(verticalAlignment = Alignment.CenterVertically) {
            InlineSpinner()
            Spacer(Modifier.width(10.dp))
            Text(
                text = strings.setup.projectPreparationInProgressNotice,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = colors.secondaryText,
            )
        }

        ProjectOnboardingOutcome.Ready -> Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(text = strings.setup.projectPreparedChip, tone = "success")
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.setup.projectPreparedNotice,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = colors.primaryText,
            )
        }

        is ProjectOnboardingOutcome.Blocked -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusChip(text = strings.setup.projectNotPreparedChip, tone = "warning")
            Text(
                text = outcome.reasonText,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                color = colors.secondaryText,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Cockpit (작업 현황)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun CockpitScreen(
    projection: CockpitProjection,
    onAction: (UiAction) -> Unit,
) {
    val strings = appStrings(LocalAppLocale.current)
    ScreenContainer {
        ScreenHero(
            eyebrow = "02 · Today",
            title = strings.cockpit.titlePrefix + (projection.projectName?.let { " · $it" } ?: ""),
            subtitle = projection.dateLabel,
            statusContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (projection.isStale) {
                        StatusChip(text = strings.cockpit.staleChip, tone = "warning")
                    }
                    if (projection.isReadOnlyDay) {
                        StatusChip(text = strings.cockpit.readOnlyChip, tone = "muted")
                    }
                }
            },
        )

        projection.runtimeSourceDiagnostics?.let { diagnostics ->
            CockpitDiagnosticsCard(
                title = "${strings.cockpit.runtimeSourceCheckTitlePrefix} (${projection.runtimeSourceLabel})",
                eyebrow = "Runtime source",
                diagnostics = diagnostics,
                strings = strings,
            )
        }

        projection.compatibilityDiagnostics?.let { diagnostics ->
            CockpitDiagnosticsCard(
                title = strings.cockpit.compatibilityCheckTitle,
                eyebrow = "Compatibility",
                diagnostics = diagnostics,
                strings = strings,
            )
        }

        projection.diagnostics?.let { diagnostics ->
            CockpitDiagnosticsCard(
                title = strings.cockpit.needsReviewTitle,
                eyebrow = strings.cockpit.diagnosticsEyebrow,
                diagnostics = diagnostics,
                strings = strings,
            )
        }

        SectionCard(title = strings.cockpit.stateTitle, eyebrow = "State") {
            KeyValueGrid(rows = cockpitStateRows(projection, strings))
        }

        SectionCard(title = strings.cockpit.artifactsTitle, eyebrow = "Artifacts") {
            InlineChips(chips = projection.artifactItems)
        }

        SectionCard(title = strings.cockpit.nextActionTitle, eyebrow = "Next action") {
            // BootstrapDay 실행 CTA는 작업 계획 화면에만 둔다 — 여기서는
            // 같은 typed action을 다시 실행하지 않고, 순수 navigation(ReviewPlan)으로 대체한다.
            val actions = cockpitActions(projection).map { item ->
                if (item.action == UiAction.BootstrapDay) {
                    item.copy(action = UiAction.ReviewPlan, label = strings.cockpit.goToPlanButton)
                } else {
                    item
                }
            }
            CockpitActionButtonGroup(actions, onAction)
        }
    }
}

@Composable
private fun CockpitDiagnosticsCard(
    title: String,
    eyebrow: String,
    diagnostics: CockpitDiagnostics,
    strings: AppStrings,
) {
    SectionCard(title = title, eyebrow = eyebrow, warning = true) {
        KeyValueGrid(
            rows = listOf(
                strings.cockpit.whatHappenedLabel to diagnostics.whatHappened,
                strings.cockpit.lastKnownGoodLabel to if (diagnostics.lastKnownGoodPreserved) {
                    strings.cockpit.lastKnownGoodPreservedValue
                } else {
                    strings.cockpit.noneValue
                },
                strings.cockpit.nextStepLabel to diagnostics.nextStep,
            ),
        )
    }
}

private fun cockpitStateRows(projection: CockpitProjection, strings: AppStrings): List<Pair<String, String>> = buildList {
    val s = strings.cockpit
    add(s.profileLabel to projection.profileLabel)
    add(s.phaseLabel to projection.phaseLabel)
    add(s.statusLabel to projection.statusLabel)
    add(s.queueStatusLabel to projection.queueStatusLabel)
    add(s.activeCardLabel to (projection.activeCardId ?: s.noneValue))
    add(s.activeSliceLabel to (projection.activeSliceId ?: s.noneValue))
    add(s.authorizedTargetLabel to (projection.authorizedTargetLabel ?: s.noneValue))
    projection.stopReasonLabel?.let { add(s.stopReasonLabel to it) }
    projection.blockedReasonLabel?.takeIf { it.isNotBlank() }?.let { add(s.blockedReasonLabel to it) }
    add(s.opsValidationLabel to projection.opsValidationLabel)
    add(s.closureLabel to projection.closureLabel)
    add(s.executionCompletedLabel to projection.executionCompletedLabel)
    add(s.lastSuccessfulReadLabel to (projection.lastSuccessfulReadAtLabel ?: s.noneValue))
    add(s.lastAttemptLabel to (projection.lastAttemptAtLabel ?: s.noneValue))
}

/** typed action identity와 정책이 정한 enabled 상태를 보존하고 primary 하나만 앞에 둔다. */
private fun cockpitActions(projection: CockpitProjection): List<CockpitActionItem> = buildList {
    projection.primaryAction?.let { add(it) }
    addAll(projection.allowedActions.filter { it.action != projection.primaryAction?.action })
}

@Composable
private fun KeyValueGrid(rows: List<Pair<String, String>>) {
    val colors = LocalHrnsColors.current
    Column {
        rows.forEachIndexed { index, (label, value) ->
            if (index > 0) {
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.borderSubtle),
                )
                Spacer(Modifier.height(14.dp))
            }
            LabelValueRow(label, value)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Strategy (오늘 할 일)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun StrategyScreen(
    projection: TodayWorkProjection,
    runStatusProjection: RunStatusProjection? = null,
    onUiEvent: (HrnsUiEvent) -> Unit = {},
) {
    val colors = LocalHrnsColors.current
    val strings = appStrings(LocalAppLocale.current)
    var showRequestModal by remember { mutableStateOf(false) }

    // 저장 성공은 feedback으로 알리고 modal을 닫는다 — 다음 저장을 위해 requestSaveSucceeded는
    // ViewModel이 다음 제출 시작 시점에 다시 false로 되돌린다.
    LaunchedEffect(projection.requestSaveSucceeded) {
        if (projection.requestSaveSucceeded) showRequestModal = false
    }

    ScreenContainer {
        ScreenHero(
            eyebrow = "03 · Plan",
            title = projection.title,
            subtitle = projection.subtitle,
            statusContent = { StatusChip(projection.statusChip) },
        )

        // 실제 Bootstrap 실행 CTA는 이 카드 한 곳에만 둔다. Missing state가
        // BootstrapDay-eligible이면 비활성 "요구사항 작성" 대신 설명과 활성 "오늘 작업 시작"을
        // 보여주고, 그렇지 않으면 기존 요구사항 작성 흐름을 그대로 보여준다.
        val bootstrapAction = projection.bootstrapAction
        if (projection.bootstrapEligible && bootstrapAction != null) {
            SectionCard(title = strings.strategy.startWorkTitle, eyebrow = "Request") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.strategy.startWorkExplanation,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                        color = colors.secondaryText,
                    )
                    HrnsActionButton(
                        action = bootstrapAction,
                        primary = true,
                        onClick = { onUiEvent(HrnsUiEvent.ActionRequested(UiAction.BootstrapDay)) },
                    )
                }
            }
        } else {
            // 요구사항을 바로 추가해야 하는 사용자의 주 동작이므로 계획 상세보다 먼저 둔다.
            // 파일명(REQUEST_INBOX.md)보다 입력 목적을 먼저 설명한다.
            SectionCard(title = strings.strategy.requestSectionTitle, eyebrow = "Request") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.strategy.requestSectionHint,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = colors.tertiaryText,
                    )
                    projection.requestInboxNotice?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = colors.accent,
                        )
                    }
                    HrnsActionButton(
                        text = strings.strategy.writeRequestButton,
                        primary = true,
                        enabled = projection.requestEditingEnabled,
                        onClick = { showRequestModal = true },
                    )
                    if (!projection.requestEditingEnabled) {
                        Text(
                            text = projection.blockedReasonLabel ?: strings.strategy.blockedNoticeFallback,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.tertiaryText,
                        )
                    }
                }
            }
        }

        DevelopmentStrategyCard(projection.developmentStrategy, strings)

        projection.sections.forEach { section ->
            ProjectionInfoCard(section)
        }

        SectionCard(title = strings.actionsSectionTitle, eyebrow = "Actions") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ActionButtonGroup(projection.actions, onAction = { action -> onUiEvent(HrnsUiEvent.ActionRequested(action)) })
                Text(
                    text = projection.note,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    ),
                    color = colors.tertiaryText,
                )
                runStatusProjection?.let { HarnessRunFeedback(it, onUiEvent, strings) }
            }
        }
    }

    if (showRequestModal) {
        RequestEntryModal(
            saving = projection.requestSaving,
            editingEnabled = projection.requestEditingEnabled,
            clearDraftAfterSave = projection.requestSaveSucceeded,
            notice = projection.requestInboxNotice,
            onSubmit = { draft -> onUiEvent(HrnsUiEvent.RequestEntrySubmitted(draft)) },
            onDismiss = { showRequestModal = false },
            strings = strings,
        )
    }
}

/**
 * 사람이 읽는 `TODAY_STRATEGY.md` 원문 전용 카드다. 문서 날짜와 읽기 전용 여부를
 * 배지로 명확히 보이고, 원문을 안전한 Markdown renderer로만 표시한다 — 과거 날짜 원문을 오늘
 * 계획으로 오인하지 않도록 날짜 배지를 항상 함께 보인다.
 */
@Composable
private fun DevelopmentStrategyCard(model: DevelopmentStrategyCardModel, strings: AppStrings) {
    val colors = LocalHrnsColors.current
    SectionCard(
        title = strings.strategy.developmentStrategyTitle,
        eyebrow = "TODAY_STRATEGY.md",
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChip(text = model.dateLabel, tone = "muted", showDot = false)
                StatusChip(
                    text = if (model.isReadOnlyDay) strings.strategy.pastRawChip else strings.strategy.rawChip,
                    tone = "muted",
                    showDot = false,
                )
            }
        },
    ) {
        val text = model.text
        if (text.isNullOrBlank()) {
            Text(
                text = if (model.isReadOnlyDay) strings.strategy.noStrategyPastNotice else strings.strategy.noStrategyTodayNotice,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = colors.tertiaryText,
            )
        } else {
            SafeMarkdownDocument(text = text)
        }
    }
}

/**
 * "요구사항 작성" modal editor다. 미저장 변경이 있는 상태에서 ESC/바깥 클릭/닫기
 * 버튼으로 닫으려 하면 먼저 확인을 요구한다 — [RequestInboxWriterAdapter]의 atomic write/optimistic
 * concurrency 계약은 이 화면이 바꾸지 않고 [onSubmit]으로만 위임한다.
 */
@Composable
private fun RequestEntryModal(
    saving: Boolean,
    editingEnabled: Boolean,
    clearDraftAfterSave: Boolean,
    notice: String?,
    onSubmit: (RequestEntryDraft) -> Unit,
    onDismiss: () -> Unit,
    strings: AppStrings,
) {
    val colors = LocalHrnsColors.current
    val e = strings.requestEditor
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(RequestEntryType.Bug) }
    var source by remember { mutableStateOf(RequestEntrySource.Human) }
    var priority by remember { mutableStateOf(RequestEntryPriority.Unknown) }
    var summary by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var constraints by remember { mutableStateOf("") }
    var showUnsavedConfirm by remember { mutableStateOf(false) }

    val isDirty = title.isNotBlank() || summary.isNotBlank() || detail.isNotBlank() || constraints.isNotBlank()

    LaunchedEffect(clearDraftAfterSave) {
        if (clearDraftAfterSave) {
            title = ""
            summary = ""
            detail = ""
            constraints = ""
        }
    }

    fun attemptClose() {
        if (isDirty) showUnsavedConfirm = true else onDismiss()
    }

    ModalDialog(title = e.modalTitle, onDismissRequest = ::attemptClose) {
        if (showUnsavedConfirm) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = e.unsavedChangesPrompt,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = colors.primaryText,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HrnsActionButton(
                        text = e.continueEditingButton,
                        primary = true,
                        enabled = true,
                        onClick = { showUnsavedConfirm = false },
                    )
                    HrnsActionButton(
                        text = e.discardAndCloseButton,
                        enabled = true,
                        onClick = onDismiss,
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = e.hint,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                    color = colors.tertiaryText,
                )
                LabeledTextField(label = e.titleFieldLabel, value = title, onValueChange = { title = it })
                EnumOptionRow(
                    label = e.typeLabel,
                    options = RequestEntryType.entries,
                    selected = type,
                    optionLabel = { it.label },
                    onSelect = { type = it },
                )
                EnumOptionRow(
                    label = e.sourceLabel,
                    options = RequestEntrySource.entries,
                    selected = source,
                    optionLabel = { it.label },
                    onSelect = { source = it },
                )
                EnumOptionRow(
                    label = e.priorityLabel,
                    options = RequestEntryPriority.entries,
                    selected = priority,
                    optionLabel = { it.label },
                    onSelect = { priority = it },
                )
                LabeledTextField(label = e.summaryFieldLabel, value = summary, onValueChange = { summary = it })
                LabeledTextField(label = e.detailFieldLabel, value = detail, onValueChange = { detail = it }, multiline = true)
                LabeledTextField(label = e.constraintsFieldLabel, value = constraints, onValueChange = { constraints = it }, multiline = true)

                notice?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = colors.accent,
                    )
                }

                val blockReason = when {
                    saving -> e.savingNotice
                    !editingEnabled -> e.notAllowedNotice
                    title.isBlank() || summary.isBlank() -> e.titleAndSummaryRequiredNotice
                    else -> null
                }

                HrnsActionButton(
                    text = if (saving) e.savingButton else e.saveButton,
                    primary = true,
                    enabled = editingEnabled && !saving && title.isNotBlank() && summary.isNotBlank(),
                    onClick = {
                        onSubmit(
                            RequestEntryDraft(
                                title = title,
                                type = type,
                                source = source,
                                priority = priority,
                                summary = summary,
                                detail = detail,
                                constraints = constraints,
                            ),
                        )
                    },
                )
                blockReason?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.tertiaryText,
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 실행 feedback — 연결 점검/작업 준비 점검 등의 진행 중·성공·실패 인라인 표시
// ─────────────────────────────────────────────────────────────────────────────

/**
 * 프로젝트 관리/작업 계획 화면 어디서든 재사용하는 인라인 실행 feedback이다. `RunStatusProjection`은
 * 실행 하나(harness 실행은 한 번에 하나만 허용)의 최신 상태만 담으므로, 여러 action 버튼이 이
 * 카드 하나를 공유해도 항상 실제로 진행 중이거나 마지막으로 실행된 action만 보여준다.
 */
@Composable
private fun HarnessRunFeedback(runStatus: RunStatusProjection, onUiEvent: (HrnsUiEvent) -> Unit, strings: AppStrings) {
    val colors = LocalHrnsColors.current
    val locale = LocalAppLocale.current

    if (runStatus.isRunning) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InlineSpinner()
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${runStatus.lastCommandKind?.displayLabel(locale) ?: strings.actionsSectionTitle} ${strings.strategy.runningSuffix}",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = colors.secondaryText,
            )
        }
        return
    }

    val kind = runStatus.lastCommandKind ?: return
    val outcome = runStatus.lastOutcome ?: return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(model = outcome)
            runStatus.lastCompletedAtLabel?.let { completedAt ->
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${strings.strategy.completedAtPrefix} $completedAt",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = colors.tertiaryText,
                )
            }
        }
        runStatus.lastSummaryLine?.let { summary ->
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                color = colors.secondaryText,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kind.toRetryAction()?.let { retryAction ->
                HrnsActionButton(
                    text = kind.retryLabel(locale),
                    enabled = true,
                    onClick = { onUiEvent(HrnsUiEvent.ActionRequested(retryAction)) },
                )
            }
            if (runStatus.cancelEnabled) {
                HrnsActionButton(
                    text = strings.strategy.cancelRunButton,
                    enabled = true,
                    onClick = { onUiEvent(HrnsUiEvent.HarnessRunCancelRequested) },
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Run (실행 기록)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun RunScreen(projection: RunStatusProjection, onUiEvent: (HrnsUiEvent) -> Unit) {
    val colors = LocalHrnsColors.current
    val strings = appStrings(LocalAppLocale.current)

    ScreenContainer {
        ScreenHero(
            eyebrow = "04 · Run",
            title = projection.title,
            subtitle = projection.subtitle,
        )

        SectionCard(title = strings.run.detailTitle, eyebrow = "Details") {
            // 기본 화면에서는 접어 둔다 — 필요할 때만 펼쳐서 보는 저수준 상세 정보다.
            var stagesExpanded by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HrnsActionButton(
                    text = if (stagesExpanded) strings.run.hideStagesButton else strings.run.showStagesButton,
                    enabled = true,
                    onClick = { stagesExpanded = !stagesExpanded },
                )
                if (stagesExpanded) {
                    projection.stages.forEachIndexed { index, stage ->
                        StageRow(index = index + 1, text = stage.displayText())
                    }
                }
            }
        }

        SectionCard(title = strings.run.consoleTitle, eyebrow = "Console") {
            ConsoleBlock(lines = projection.consoleLines)
        }

        SectionCard(title = strings.run.stageDetailTitle, eyebrow = "Detail") {
            KeyValueGrid(rows = projection.stageDetailRows)
        }

        SectionCard(title = strings.run.failuresTitle, eyebrow = "Failures") {
            InlineChips(chips = projection.failureChips)
        }

        SectionCard(title = strings.actionsSectionTitle, eyebrow = "Actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HrnsActionButton(
                    text = strings.run.cancelRunButton,
                    enabled = projection.cancelEnabled,
                    onClick = { onUiEvent(HrnsUiEvent.HarnessRunCancelRequested) },
                )
                HrnsActionButton(
                    text = strings.run.forceReleaseLockButton,
                    enabled = projection.forceReleaseEnabled,
                    onClick = { onUiEvent(HrnsUiEvent.LockForceReleaseRequested) },
                )
            }
        }
    }
}

@Composable
private fun StageRow(index: Int, text: String) {
    val colors = LocalHrnsColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceMuted, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(colors.accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = index.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                ),
                fontWeight = FontWeight.Bold,
                color = colors.onAccent,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                letterSpacing = (-0.1).sp,
            ),
            color = colors.primaryText,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ConsoleBlock(lines: List<String>) {
    val colors = LocalHrnsColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceMuted, RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // 콘솔 헤더 (점 3개)
        Row(verticalAlignment = Alignment.CenterVertically) {
            ConsoleDot(colors.danger)
            Spacer(Modifier.width(6.dp))
            ConsoleDot(colors.warning)
            Spacer(Modifier.width(6.dp))
            ConsoleDot(colors.success)
            Spacer(Modifier.width(14.dp))
            Text(
                text = "console",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                ),
                color = colors.tertiaryText,
            )
        }
        Spacer(Modifier.height(4.dp))

        lines.forEach { line ->
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = "›",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                    ),
                    color = colors.accent,
                    modifier = Modifier.width(18.dp),
                )
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    ),
                    color = colors.primaryText,
                )
            }
        }
    }
}

@Composable
private fun ConsoleDot(color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .size(9.dp)
            .background(color.copy(alpha = 0.85f), CircleShape),
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Recovery (복구 센터 · 마감 확인)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun RecoveryScreen(projection: RecoveryProjection, onUiEvent: (HrnsUiEvent) -> Unit = {}) {
    val colors = LocalHrnsColors.current
    val strings = appStrings(LocalAppLocale.current)
    var incompleteHandoffAcknowledged by remember(projection.incompleteHandoffItems) { mutableStateOf(false) }

    ScreenContainer {
        ScreenHero(
            eyebrow = "05 · Recovery",
            title = projection.title,
            subtitle = projection.subtitle,
        )

        val card = projection.activeCard
        if (card != null) {
            SectionCard(title = card.title, eyebrow = strings.recovery.activeCardEyebrow) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RecoveryFact(label = strings.recovery.whatHappenedLabel, value = card.whatHappened)
                    RecoveryFact(label = strings.recovery.preservedRecordLabel, value = card.preservedRecord)
                    RecoveryFact(label = strings.recovery.allowedNextActionLabel, value = card.allowedNextAction)
                }
            }
        } else {
            SectionCard(title = strings.recovery.noIssueTitle, eyebrow = "Recovery") {
                Text(
                    text = strings.recovery.noIssueNotice,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = colors.secondaryText,
                )
            }
        }

        SectionCard(title = strings.recovery.closureChecklistTitle, eyebrow = "Closure") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                InlineChips(chips = projection.closureChecklistRows)
                Text(
                    text = projection.closureNote,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                    color = colors.secondaryText,
                )
                if (projection.incompleteHandoffItems.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        projection.incompleteHandoffItems.forEach { item ->
                            Text(
                                text = "• $item",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                ),
                                color = colors.tertiaryText,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = incompleteHandoffAcknowledged,
                                onCheckedChange = { incompleteHandoffAcknowledged = it },
                            )
                            Text(
                                text = strings.recovery.acknowledgeIncompleteHandoffLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = colors.primaryText,
                            )
                        }
                    }
                }
            }
        }

        SectionCard(title = strings.recovery.readOnlyDiagnosticsTitle, eyebrow = strings.recovery.diagnosticsEyebrow) {
            KeyValueGrid(
                rows = listOf(
                    strings.recovery.continuityDiagnosticsLabel to projection.continuityDiagnosticsLabel,
                    strings.recovery.usageLedgerLabel to projection.usageLedgerLabel,
                    strings.recovery.failureHistoryLabel to projection.failureHistoryLabel,
                    strings.recovery.lastKnownGoodStateLabel to projection.lastKnownGoodLabel,
                    strings.recovery.compatibilityLabel to projection.compatibilityLabel,
                    strings.recovery.lockLabel to projection.lockLabel,
                ),
            )
        }

        SectionCard(title = strings.actionsSectionTitle, eyebrow = "Actions") {
            val gatedActions = projection.actions.map { action ->
                if (
                    action.action == UiAction.RunClosureValidation &&
                    projection.incompleteHandoffItems.isNotEmpty()
                ) {
                    action.copy(
                        enabled = projection.closureValidationEnabledAfterAcknowledgement &&
                            incompleteHandoffAcknowledged,
                    )
                } else {
                    action
                }
            }
            ActionButtonGroup(gatedActions, onAction = { action ->
                if (action == UiAction.RunClosureValidation) {
                    onUiEvent(HrnsUiEvent.ClosureValidationRequested(incompleteHandoffAcknowledged))
                } else {
                    onUiEvent(HrnsUiEvent.ActionRequested(action))
                }
            })
        }
    }
}

@Composable
private fun RecoveryFact(label: String, value: String) {
    val colors = LocalHrnsColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            fontWeight = FontWeight.SemiBold,
            color = colors.secondaryText,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
            color = colors.primaryText,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Path probe row
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PathProbeRow(result: PathProbeResult) {
    val colors = LocalHrnsColors.current
    val locale = LocalAppLocale.current

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = result.label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    letterSpacing = (-0.1).sp,
                ),
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
            )
            StatusChip(
                text = result.state.localizedLabel(locale),
                tone = result.state.tone(),
            )
        }
        val pathPart = result.rawPath?.takeIf { it.isNotBlank() }
        if (pathPart != null) {
            Text(
                text = pathPart,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                ),
                color = colors.secondaryText,
            )
        }
        if (result.message.isNotBlank()) {
            Text(
                text = localizeInfraLabel(result.message, locale),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = colors.tertiaryText,
            )
        }
        // 미설정 상태에는 단순 label만 두지 않고, 무엇이 없고 어디서 채우는지
        // 안내한다. 등록·경로 지정은 모두 이 화면(프로젝트 관리) 아래 카드에서 이뤄진다.
        if (result.state == PathProbeState.NotConfigured) {
            Text(
                text = result.unsetGuidance(locale),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = colors.accent,
            )
        }
    }
}

private fun PathProbeResult.unsetGuidance(locale: io.hrns_now.core.domain.model.AppLocale): String =
    when (locale) {
        io.hrns_now.core.domain.model.AppLocale.Korean -> when (label) {
            "KitRoot" -> "기본값은 기본 Harness Kit입니다. 외부 Harness Kit을 쓰려면 아래 프로젝트 관리 > 고급 설정에서 경로를 지정하세요."
            "WorkspaceRoot" -> "아래 프로젝트 관리에서 프로젝트를 등록하면 Workspace root가 채워집니다."
            "ProjectRoot" -> "아래 프로젝트 관리에서 프로젝트를 등록하면 Repository root가 채워집니다."
            else -> "선택 항목입니다. 필요하면 프로젝트 등록 시 함께 지정하세요."
        }
        io.hrns_now.core.domain.model.AppLocale.English -> when (label) {
            "KitRoot" -> "The default is the Default Harness Kit. To use an external Harness Kit, set the path in project management > advanced settings below."
            "WorkspaceRoot" -> "Registering a project in project management below fills in the workspace root."
            "ProjectRoot" -> "Registering a project in project management below fills in the repository root."
            else -> "This is optional. Set it together when registering a project if needed."
        }
    }

private fun PathProbeState.localizedLabel(locale: io.hrns_now.core.domain.model.AppLocale): String =
    when (locale) {
        io.hrns_now.core.domain.model.AppLocale.Korean -> when (this) {
            PathProbeState.NotConfigured -> "미설정"
            PathProbeState.Exists -> "확인됨"
            PathProbeState.Missing -> "없음"
            PathProbeState.NotReadable -> "읽기 불가"
            PathProbeState.WrongType -> "유형 불일치"
            PathProbeState.Unknown -> "확인 필요"
        }
        io.hrns_now.core.domain.model.AppLocale.English -> when (this) {
            PathProbeState.NotConfigured -> "Not configured"
            PathProbeState.Exists -> "Confirmed"
            PathProbeState.Missing -> "Missing"
            PathProbeState.NotReadable -> "Not readable"
            PathProbeState.WrongType -> "Wrong type"
            PathProbeState.Unknown -> "Needs review"
        }
    }

private fun PathProbeState.tone(): String =
    when (this) {
        PathProbeState.Exists -> "success"
        PathProbeState.Missing -> "warning"
        PathProbeState.NotReadable -> "danger"
        PathProbeState.WrongType -> "danger"
        PathProbeState.NotConfigured -> "muted"
        PathProbeState.Unknown -> "muted"
    }

private fun io.hrns_now.app.presentation.model.StatusChipModel.displayText(): String =
    if (value.isBlank()) label else "$label · $value"
