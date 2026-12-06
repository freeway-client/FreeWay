package com.v2ray.ang.vm

import com.v2ray.ang.dto.GroupMapItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class GroupSelectionTest {

    private fun groups(vararg ids: String): List<GroupMapItem> =
        ids.map { GroupMapItem(id = it, remarks = it) }

    @Test
    fun keepsSelectedGroupWhenItHasServers() {
        val groups = groups("default", "sub-a")
        val counts = mapOf("default" to 0, "sub-a" to 5)
        assertEquals("sub-a", firstNonEmptyGroupId(groups, "sub-a", counts))
    }

    @Test
    fun movesToFirstNonEmptyGroupWhenSelectedIsEmpty() {
        val groups = groups("default", "sub-a", "sub-b")
        val counts = mapOf("default" to 0, "sub-a" to 3, "sub-b" to 7)
        assertEquals("sub-a", firstNonEmptyGroupId(groups, "default", counts))
    }

    @Test
    fun firstNonEmptyGroupFollowsTabOrder() {
        val groups = groups("sub-a", "default", "sub-b")
        val counts = mapOf("sub-a" to 2, "default" to 0, "sub-b" to 9)
        assertEquals("sub-a", firstNonEmptyGroupId(groups, "default", counts))
    }

    @Test
    fun keepsSelectionWhenEveryGroupIsEmpty() {
        val groups = groups("default", "sub-a")
        val counts = mapOf("default" to 0, "sub-a" to 0)
        assertEquals("default", firstNonEmptyGroupId(groups, "default", counts))
    }

    @Test
    fun keepsSelectionForSingleGroup() {
        val groups = groups("default")
        assertEquals("default", firstNonEmptyGroupId(groups, "default", mapOf("default" to 0)))
    }

    @Test
    fun keepsUnknownSelectionUnchanged() {
        val groups = groups("default", "sub-a")
        val counts = mapOf("default" to 4, "sub-a" to 6)
        assertEquals("stale-id", firstNonEmptyGroupId(groups, "stale-id", counts))
    }

    @Test
    fun missingCountsAreTreatedAsEmpty() {
        val groups = groups("default", "sub-a")
        assertEquals("default", firstNonEmptyGroupId(groups, "default", emptyMap()))
        assertEquals(
            "sub-a",
            firstNonEmptyGroupId(groups, "default", mapOf("sub-a" to 1))
        )
    }

    @Test
    fun newlyImportedGroupIsTheFirstIdAbsentBefore() {
        val before = setOf("default", "sub-a")
        assertEquals("sub-b", newlyImportedGroupId(before, listOf("default", "sub-a", "sub-b")))
        assertEquals("sub-b", newlyImportedGroupId(before, listOf("sub-b", "sub-c", "default")))
    }

    @Test
    fun newlyImportedGroupIsNullWhenNothingWasCreated() {
        val before = setOf("default", "sub-a")
        assertNull(newlyImportedGroupId(before, listOf("sub-a", "default")))
        assertNull(newlyImportedGroupId(before, emptyList()))
    }
}
