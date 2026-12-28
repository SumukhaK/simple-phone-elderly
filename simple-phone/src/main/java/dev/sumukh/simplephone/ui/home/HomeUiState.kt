package dev.sumukh.simplephone.ui.home

import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.ProtectionStateMapper
import dev.sumukh.simplephone.core.ReasonCopy
import dev.sumukh.simplephone.core.StatusCopy

/** UI state for Home and Health details. */
data class HomeUiState(
    val state: ProtectionState = ProtectionState.UNKNOWN,
    val statusCopy: StatusCopy = ProtectionStateMapper.statusCopy(ProtectionState.UNKNOWN),
    val reasons: List<ReasonCopy> = emptyList(),
    val lastCheckInAt: Long? = null,
    val nextExpectedAt: Long? = null,
    val foregroundServiceRunning: Boolean = false,
    val loading: Boolean = true,
)
