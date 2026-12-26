package com.example.khlink

import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageDeliveryState
import com.example.khlink.core.domain.model.MessageReaction
import com.example.khlink.core.domain.model.MessageType
import com.example.khlink.core.domain.model.toggleReaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageModelTest {

    @Test
    fun deliveryState_pendingWhileSending() {
        val base = Message(id = "1", chatId = "chat", senderId = "me")
        assertEquals(
            MessageDeliveryState.SENDING,
            base.copy(isSending = true, status = "sent").deliveryState
        )
        assertEquals(
            MessageDeliveryState.SENDING,
            base.copy(status = "sending").deliveryState
        )
        assertEquals(
            MessageDeliveryState.SENDING,
            base.copy(status = "pending").deliveryState
        )
        assertEquals(
            MessageDeliveryState.SENDING,
            base.copy(status = "failed").deliveryState
        )
    }

    @Test
    fun deliveryState_sentAndRead() {
        val base = Message(id = "1", chatId = "chat", senderId = "me")
        assertEquals(
            MessageDeliveryState.SENT,
            base.copy(status = "sent").deliveryState
        )
        assertEquals(
            MessageDeliveryState.SENT,
            base.deliveryState
        )
        assertEquals(
            MessageDeliveryState.READ,
            base.copy(isRead = true).deliveryState
        )
        assertEquals(
            MessageDeliveryState.READ,
            base.copy(isRead = true, isSending = true, status = "sending").deliveryState
        )
    }

    @Test
    fun applyReadReceipt_marksOwnMessageReadWhenPeerReads() {
        val mine = Message(
            id = "m1",
            chatId = "chat",
            senderId = "me",
            type = MessageType.TEXT,
            status = "sent"
        )
        val updated = mine.applyReadReceipt(readerId = "peer", currentUserId = "me")
        assertTrue(updated.isRead)
        assertEquals(listOf("peer"), updated.readBy)
    }

    @Test
    fun applyReadReceipt_ignoresOwnReadOfOwnMessage() {
        val mine = Message(
            id = "m1",
            chatId = "chat",
            senderId = "me",
            status = "sent"
        )
        val updated = mine.applyReadReceipt(readerId = "me", currentUserId = "me")
        assertFalse(updated.isRead)
        assertEquals(listOf("me"), updated.readBy)
    }

    @Test
    fun applyReadReceipt_marksIncomingMessageReadForCurrentUser() {
        val incoming = Message(
            id = "m2",
            chatId = "chat",
            senderId = "peer"
        )
        val readByMe = incoming.applyReadReceipt(readerId = "me", currentUserId = "me")
        assertTrue(readByMe.isRead)
        assertEquals(listOf("me"), readByMe.readBy)

        val readByPeer = incoming.applyReadReceipt(readerId = "peer", currentUserId = "me")
        assertFalse(readByPeer.isRead)
    }

    @Test
    fun applyReadReceipt_deduplicatesReaders() {
        val mine = Message(
            id = "m1",
            chatId = "chat",
            senderId = "me",
            readBy = listOf("peer")
        )
        val updated = mine.applyReadReceipt(readerId = "peer", currentUserId = "me")
        assertTrue(updated.isRead)
        assertEquals(listOf("peer"), updated.readBy)
    }

    @Test
    fun toggleReaction_addsCountsAndRemoves() {
        val added = emptyList<MessageReaction>().toggleReaction("❤️", "me")
        assertEquals(1, added.size)
        assertEquals(1, added.first().count)
        assertEquals(listOf("me"), added.first().users)

        val peerAlso = added.toggleReaction("❤️", "peer")
        assertEquals(1, peerAlso.size)
        assertEquals(2, peerAlso.first().count)
        assertEquals(listOf("me", "peer"), peerAlso.first().users)

        val onlyPeer = peerAlso.toggleReaction("❤️", "me")
        assertEquals(1, onlyPeer.size)
        assertEquals(1, onlyPeer.first().count)
        assertEquals(listOf("peer"), onlyPeer.first().users)

        val removed = onlyPeer.toggleReaction("❤️", "peer")
        assertTrue(removed.isEmpty())
    }

    @Test
    fun toggleReaction_keepsOtherEmojis() {
        val reactions = listOf(
            MessageReaction(emoji = "🔥", count = 1, users = listOf("peer")),
            MessageReaction(emoji = "❤️", count = 1, users = listOf("me"))
        )
        val updated = reactions.toggleReaction("🔥", "me")
        assertEquals(2, updated.size)
        val fire = updated.first { it.emoji == "🔥" }
        assertEquals(2, fire.count)
        assertEquals(listOf("peer", "me"), fire.users)
        assertEquals("❤️", updated.last().emoji)
    }

    @Test
    fun toggleReaction_fallsBackToMeWhenUserIdBlank() {
        val added = emptyList<MessageReaction>().toggleReaction("👍", null)
        assertEquals(listOf("me"), added.first().users)
        assertTrue(added.toggleReaction("👍", " ").isEmpty())
    }
}
