package com.samant.airsend.presentation.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.samant.airsend.domain.model.FileItem
import com.samant.airsend.presentation.share.ShareScreen

/**
 * Entry point for showing the share sheet
 * Can be called from MainActivity or as a bottom sheet modal
 */
@Composable
fun ShareSheetWrapper(
    files: List<FileItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    ShareScreen(
        files = files,
        onDismiss = onDismiss,
        modifier = modifier
    )
}
