package com.ascend

import android.app.Application
import com.ascend.core.common.CommunityFeatures
import com.ascend.core.data.community.AuthLinkCoordinator
import com.ascend.core.data.repository.BuildProfileRefresher
import com.ascend.core.data.repository.ClassAwakeningObserver
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class AscendApplication : Application() {
    @Inject
    lateinit var buildProfileRefresher: BuildProfileRefresher

    @Inject
    lateinit var classAwakeningObserver: ClassAwakeningObserver

    @Inject
    lateinit var authLinkCoordinator: AuthLinkCoordinator

    override fun onCreate() {
        super.onCreate()
        // Guarded so a boot without Hilt injection (e.g. some test harnesses) can't crash onCreate.
        // Keep the read-only Build snapshot fresh as new verified activity is written.
        if (::buildProfileRefresher.isInitialized) {
            buildProfileRefresher.start()
        }
        // Record permanent class awakenings from the cached Build snapshot. The observer swallows
        // its own failures, so a missing profile or a closed database cannot take down startup.
        if (::classAwakeningObserver.isInitialized) {
            classAwakeningObserver.start()
        }
        // Restore/track the remote identity link from the live auth session (never touches Room).
        // Skipped while Community is flagged off so boot does not observe or sync a remote session.
        if (::authLinkCoordinator.isInitialized) {
            authLinkCoordinator.start(communityEnabled = CommunityFeatures.isEnabled)
        }
    }
}
