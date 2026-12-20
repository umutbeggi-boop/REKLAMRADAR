package com.musteriradari.app

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class FeedWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        val sp = applicationContext.getSharedPreferences("radar", Context.MODE_PRIVATE)
        val feeds = Feeds.list(sp)
        if (feeds.isEmpty()) return Result.success()
        val seen = Feeds.seen(sp)
        val fresh = mutableListOf<Feeds.Entry>()
        for (u in feeds) {
            val items = try { Feeds.parse(Feeds.fetch(u)) } catch (e: Exception) { continue }
            val first = !sp.getBoolean(Feeds.baseKey(u), false)
            for (it in items) {
                if (seen.add(it.id) && !first) fresh.add(it)
            }
            sp.edit().putBoolean(Feeds.baseKey(u), true).apply()
        }
        Feeds.saveSeen(sp, seen)
        if (fresh.isNotEmpty()) Notifier.show(applicationContext, fresh)
        return Result.success()
    }

    companion object {
        private val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<FeedWorker>(15, TimeUnit.MINUTES).setConstraints(net).build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("feeds", ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun runNow(ctx: Context) {
            WorkManager.getInstance(ctx).enqueue(OneTimeWorkRequestBuilder<FeedWorker>().setConstraints(net).build())
        }
    }
}
