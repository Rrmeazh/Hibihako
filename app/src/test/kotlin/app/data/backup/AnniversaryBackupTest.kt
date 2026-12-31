package io.hibihako.app.data.backup

import io.hibihako.app.data.database.AnniversaryEntity
import io.hibihako.app.data.database.TagEntity
import org.junit.Assert.assertThrows
import org.junit.Test

class AnniversaryBackupTest {
    private val tags = listOf(
        TagEntity("全部", 1), TagEntity("无标签", 2),
        TagEntity("All", 3), TagEntity("Untagged", 4),
    )

    private fun event(id: Long, tagId: Long?) =
        PendingAnniversary(AnniversaryEntity("Example", 0, tagId, id = id), null)

    @Test
    fun builtInLabelsInAnyLanguageAreValidUserData() {
        validateBackupLinks(tags, tags.map { event(it.id, it.id) } + event(5, null))
    }

    @Test
    fun duplicateNamesAndInvalidReferencesAreStillRejected() {
        assertThrows(InvalidBackupException::class.java) {
            validateBackupLinks(tags + TagEntity("ALL", 5), emptyList())
        }
        assertThrows(InvalidBackupException::class.java) {
            validateBackupLinks(tags, listOf(event(1, 5)))
        }
    }
}
