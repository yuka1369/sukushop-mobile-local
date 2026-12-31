package com.minamowish.backend

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** 他アプリから届きうる不正な Intent（MainActivity は exported）への耐性 */
@RunWith(RobolectricTestRunner::class)
class IncomingRequestTest {
  private val pkg = "com.minamowish.own"
  private fun open(id: String) = Intent().putExtra(ReminderReceiver.EXTRA_OPEN_WISH_ID, id)
  private fun send(uri: String) = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))

  @Test fun `ids that would break navigation are rejected`() {
    listOf("a/b/c", "../settings", "{wishId}", "", " ", "1-1-1-1-1", "x".repeat(10_000))
      .forEach { assertNull(parseIncomingRequest(open(it), pkg)) }
    val id = "3f2b8c1e-0f5a-4c1d-9a7e-2b6d5c4e3f21"
    assertEquals(IncomingRequest.OpenWish(id), parseIncomingRequest(open(id), pkg))
  }

  @Test fun `private files and own providers cannot be imported`() {
    listOf(
      "file:///data/data/$pkg/databases/minamo.db", "content://$pkg.androidx-startup/x",
      "content://0@$pkg.files/x", "https://example.com/a.png", "content:///nohost",
    ).forEach { assertNull(it, parseIncomingRequest(send(it), pkg)) }
  }

  @Test fun `normal share is accepted and long text is capped`() {
    val intent = send("content://media/external/images/1").putExtra(Intent.EXTRA_TEXT, "あ".repeat(100_000))
    val request = parseIncomingRequest(intent, pkg) as IncomingRequest.ImportImages
    assertEquals(1, request.uris.size)
    assertEquals(4_000, request.sharedText?.length)
  }

  @Test fun `wrong extra type does not crash`() =
    assertNull(parseIncomingRequest(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, "text"), pkg))

  @Test fun `relaunch from recents does not import again`() =
    assertNull(
      parseIncomingRequest(
        send("content://media/external/images/1").addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY), pkg,
      ),
    )
}
