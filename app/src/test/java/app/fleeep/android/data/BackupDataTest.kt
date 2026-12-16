package app.fleeep.android.data

import org.junit.Test

class BackupDataTest {
    @Test fun readsV1WithoutLosingLiteralTextAndRejectsInvalidDocuments() = checkBackupCodecContract()

    @Test fun publishesOnlyCompletedPrivateMediaWrites() = checkPrivateMediaContract()
}
