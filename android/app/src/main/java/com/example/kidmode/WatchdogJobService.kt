package com.example.kidmode

import android.app.job.JobParameters
import android.app.job.JobService
import com.example.NamoboApp
import com.example.data.db.entity.DayStatEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WatchdogJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        val app = application as? NamoboApp ?: return false
        scope.launch {
            runCatching {
                val prefs = app.repository.prefs.current()
                if (prefs.kidModeActive && !KidModeService.isRunning) {
                    val today = app.repository.effectiveDate().toString()
                    val existing = app.repository.db.usageDao().getDayStat(prefs.activeChildId, today)
                    app.repository.db.usageDao().upsertDayStat(
                        DayStatEntity(
                            childId = prefs.activeChildId,
                            date = today,
                            trackingGapSeconds = (existing?.trackingGapSeconds ?: 0) + 900,
                            mediaNotPausedCount = existing?.mediaNotPausedCount ?: 0
                        )
                    )
                    if (PermissionHelper.hasUsageAccess(this@WatchdogJobService)) {
                        KidModeService.start(this@WatchdogJobService)
                    }
                }
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
