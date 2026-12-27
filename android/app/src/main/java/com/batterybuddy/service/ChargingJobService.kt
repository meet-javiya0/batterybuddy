package com.batterybuddy.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.batterybuddy.di.AppModule

/**
 * Starts monitoring when the phone is charging. A job is used because apps are no longer sent the
 * "power connected" broadcast while they are not running.
 */
class ChargingJobService : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        val appModule = AppModule.getInstance(this)
        if (!appModule.batteryRepository.isMonitoringEnabled || BatteryMonitorService.isRunning) {
            return false
        }
        appModule.monitoringController.startSession()
        // Run again shortly to check that the service did start, and retry if not
        jobFinished(params, true)
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    companion object {
        const val JOB_ID = 1
        private const val RETRY_MS = 30_000L

        fun schedule(context: Context) {
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, ChargingJobService::class.java))
                .setRequiresCharging(true)
                .setPersisted(true)
                .setBackoffCriteria(RETRY_MS, JobInfo.BACKOFF_POLICY_LINEAR)
                .build()
            context.getSystemService(JobScheduler::class.java).schedule(job)
        }

        fun cancel(context: Context) {
            context.getSystemService(JobScheduler::class.java).cancel(JOB_ID)
        }
    }
}
