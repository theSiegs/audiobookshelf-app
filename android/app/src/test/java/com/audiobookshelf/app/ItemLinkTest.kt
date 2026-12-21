package com.audiobookshelf.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ItemLinkTest {
  @Test
  fun playBecomesOpen() {
    assertEquals("audiobookshelf://item/abc-123?action=open", ItemLink.withoutPlay("audiobookshelf://item/abc-123?action=play"))
    assertEquals("audiobookshelf://item/abc?episodeId=ep1&action=open", ItemLink.withoutPlay("audiobookshelf://item/abc?episodeId=ep1&action=play"))
  }

  @Test
  fun leavesOtherLinksAlone() {
    assertNull(ItemLink.withoutPlay("audiobookshelf://item/abc?action=read"))
    assertNull(ItemLink.withoutPlay("audiobookshelf://item/abc"))
    assertNull(ItemLink.withoutPlay("audiobookshelf://oauth?code=x&action=play"))
    assertNull(ItemLink.withoutPlay("https://item/abc?action=play"))
    assertNull(ItemLink.withoutPlay("not a uri ::"))
    assertNull(ItemLink.withoutPlay(null))
  }
}
