package com.nuvio.app.features.cloudstream

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey
import java.io.File

internal actual object CloudStreamPlatformStorage {
    private const val stateKey = "cloudstream_state"
    private var activeProfileId = 1
    private val store = DesktopStorage.store("nuvio_cloudstream_storage")

    actual fun initialize(context: Any?) = Unit

    actual fun setActiveProfile(profileId: Int) {
        activeProfileId = profileId.coerceAtLeast(1)
    }

    actual fun loadState(profileId: Int): String? =
        store.getString(ProfileScopedKey.of("${stateKey}_$profileId"))

    actual fun saveState(profileId: Int, payload: String) {
        store.putString(ProfileScopedKey.of("${stateKey}_$profileId"), payload)
    }

    actual fun savePackageAtomically(storageKey: String, bytes: ByteArray) {
        val dir = packagesDirectory()
        dir.mkdirs()
        val destination = File(dir, "$storageKey.cs3")
        val temp = File(dir, "$storageKey-${System.currentTimeMillis()}.tmp")
        temp.writeBytes(bytes)
        if (!temp.renameTo(destination)) {
            destination.delete()
            temp.renameTo(destination)
        }
    }

    actual fun packageExists(storageKey: String): Boolean {
        val file = File(packagesDirectory(), "$storageKey.cs3")
        return file.exists()
    }

    actual fun migratePackage(oldStorageKey: String, newStorageKey: String): Boolean {
        val source = File(packagesDirectory(), "$oldStorageKey.cs3")
        val destination = File(packagesDirectory(), "$newStorageKey.cs3")
        if (destination.exists()) return true
        if (source.exists()) return source.renameTo(destination)
        return false
    }

    actual fun packagePath(storageKey: String): String? {
        val file = File(packagesDirectory(), "$storageKey.cs3")
        return if (file.exists()) file.absolutePath else null
    }

    actual fun deletePackage(storageKey: String) {
        val file = File(packagesDirectory(), "$storageKey.cs3")
        file.delete()
    }

    actual fun clearPackages() {
        packagesDirectory().deleteRecursively()
    }

    actual fun clearAllState() {
        (1..20).forEach { profileId ->
            store.remove(ProfileScopedKey.of("${stateKey}_$profileId"))
        }
    }

    private fun packagesDirectory(): File {
        val home = System.getProperty("user.home")
        return File(home, ".nuvio/cloudstream/packages/profile-$activeProfileId")
    }
}
