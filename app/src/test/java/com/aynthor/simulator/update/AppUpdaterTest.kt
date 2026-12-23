package com.aynthor.simulator.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URL

class AppUpdaterTest {

    @Test
    fun isRemoteNewer_ignoresBuildSuffix() {
        assertFalse(AppUpdater.isRemoteNewer("2.9.8-pre", "v2.9.8-pre-b89"))
        assertFalse(AppUpdater.isRemoteNewer("2.9.8-pre", "2.9.8-pre-b120"))
        assertFalse(AppUpdater.isRemoteNewer("2.9.8", "v2.9.8-b99"))
    }

    @Test
    fun isRemoteNewer_comparesMajorMinorPatchAndStages() {
        assertTrue(AppUpdater.isRemoteNewer("2.9.8-alpha", "v2.9.8-beta"))
        assertTrue(AppUpdater.isRemoteNewer("2.9.8-beta", "v2.9.8-pre"))
        assertTrue(AppUpdater.isRemoteNewer("2.9.8-pre", "v2.9.8-pre2"))
        assertTrue(AppUpdater.isRemoteNewer("2.9.8-pre", "v2.9.8-rc1"))
        assertTrue(AppUpdater.isRemoteNewer("2.9.8-rc1", "v2.9.8"))
        assertTrue(AppUpdater.isRemoteNewer("2.9.8", "v2.9.9-pre-b90"))
        assertTrue(AppUpdater.isRemoteNewer("2.9.8", "V2.10.0"))
        assertTrue(AppUpdater.isRemoteNewer("2.9.8", "3.0.0-alpha1"))

        assertFalse(AppUpdater.isRemoteNewer("2.9.9-pre", "v2.9.8"))
        assertFalse(AppUpdater.isRemoteNewer("2.9.9", "v2.9.9-rc1"))
        assertFalse(AppUpdater.isRemoteNewer("3.0.0", "v2.9.99"))
    }

    @Test
    fun isTrustedGitHubDownloadUrl_allowsHttpsGitHubHosts() {
        assertTrue(AppUpdater.isTrustedGitHubDownloadUrl(URL("https://github.com/wasney/DroidDS/releases/download/v2.9.9-pre/DroiDS.apk")))
        assertTrue(AppUpdater.isTrustedGitHubDownloadUrl(URL("https://api.github.com/repos/wasney/DroidDS/releases")))
        assertTrue(AppUpdater.isTrustedGitHubDownloadUrl(URL("https://objects.githubusercontent.com/github-production-release-asset/123")))
        assertTrue(AppUpdater.isTrustedGitHubDownloadUrl(URL("https://release-assets.github.com/file.apk")))
    }

    @Test
    fun isTrustedGitHubDownloadUrl_rejectsHttpAndSpoofedHosts() {
        assertFalse(AppUpdater.isTrustedGitHubDownloadUrl(URL("http://github.com/wasney/DroidDS/releases/download/v2.9.9/app.apk")))
        assertFalse(AppUpdater.isTrustedGitHubDownloadUrl(URL("https://evilgithub.com/app.apk")))
        assertFalse(AppUpdater.isTrustedGitHubDownloadUrl(URL("https://github.com.evil.example/app.apk")))
        assertFalse(AppUpdater.isTrustedGitHubDownloadUrl(URL("https://notgithubusercontent.com/app.apk")))
        assertFalse(AppUpdater.isTrustedGitHubDownloadUrl(URL("https://example.com/app.apk")))
    }
}
