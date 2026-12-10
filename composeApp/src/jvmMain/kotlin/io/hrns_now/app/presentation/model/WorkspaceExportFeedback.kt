package io.hrns_now.app.presentation.model

import io.hrns_now.core.domain.model.ProjectId
import io.hrns_now.core.port.WorkspaceExportExclusions

sealed interface WorkspaceExportFeedback {
    data object Idle : WorkspaceExportFeedback
    data object Loading : WorkspaceExportFeedback

    data class Preview(
        val projectId: ProjectId,
        val dateCount: Int,
        val fileCount: Int,
        val totalBytes: Long,
        val missingRequired: List<String>,
        val excluded: WorkspaceExportExclusions,
        val suggestedFileName: String,
    ) : WorkspaceExportFeedback

    data object Exporting : WorkspaceExportFeedback
}
