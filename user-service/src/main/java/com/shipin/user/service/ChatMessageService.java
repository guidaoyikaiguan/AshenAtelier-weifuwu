package com.shipin.user.service;

import com.shipin.common.entity.po.ChatMessage;
import com.shipin.common.entity.vo.ChatSessionWithUser;

import java.util.List;

public interface ChatMessageService {
    List<ChatMessage> getChatMessage(Integer userId, Integer otherUserId);

    void sendMessage(Integer senderId, Integer receiverId, String content);

    void markAllAsRead(Integer userId, Integer otherUserId);

    Integer getUnreadCount(Integer userId, Integer otherUserId);

    Integer getAllUnreadCount(Integer userId);

    List<ChatSessionWithUser> getSessions(Integer userId);
}
