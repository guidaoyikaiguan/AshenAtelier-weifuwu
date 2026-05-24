package com.shipin.user.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shipin.common.entity.po.ChatMessage;
import com.shipin.common.entity.query.ChatSession;
import com.shipin.common.entity.vo.ChatSessionWithUser;
import com.shipin.common.mappers.ChatMessageMapper;
import com.shipin.common.mappers.ChatSessionMapper;
import com.shipin.user.service.ChatMessageService;
import com.shipin.user.websocket.ChatWebSocket;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("chatMessageService")
public class ChatMessageServiceImpl implements ChatMessageService {

    private static final String AI_SERVICE_URL = "http://ai-agent-service:8084/api/ai/chat/message";
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Resource
    private ChatMessageMapper chatMessageMapper;
    @Resource
    private ChatSessionMapper chatSessionMapper;

    @Override
    @Transactional
    public List<ChatMessage> getChatMessage(Integer userId,Integer otherUserId) {
        try {
            //标记所以消息为已读
            chatMessageMapper.markAllAsRead(userId, otherUserId);
            //获取聊天记录
            List<ChatMessage> chatMessages=chatMessageMapper.getMessages(userId, otherUserId);
            return chatMessages;
        }catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }

    @Override
    @Transactional
    public void sendMessage(Integer senderId, Integer receiverId, String content) {
        // AI 助手路由：receiverId == 0 时发送给 AI
        if (receiverId != null && receiverId == 0) {
            // 1. 保存用户消息
            ChatMessage userMessage = new ChatMessage();
            userMessage.setSenderId(senderId);
            userMessage.setReceiverId(0);
            userMessage.setContent(content);
            userMessage.setSendTime(new Date());
            chatMessageMapper.insertMessage(userMessage);

            // 2. 调用 AI 服务获取回复
            String reply;
            try {
                Map<String, Object> reqBody = new HashMap<>();
                reqBody.put("message", content);
                reqBody.put("user_id", senderId);

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(reqBody, headers);

                ResponseEntity<String> response = restTemplate.postForEntity(AI_SERVICE_URL, requestEntity, String.class);
                JsonNode root = objectMapper.readTree(response.getBody());
                reply = root.path("data").path("reply").asText(null);
                if (reply == null) {
                    reply = "[AI 暂时无法回复，请稍后再试]";
                }
            } catch (Exception e) {
                e.printStackTrace();
                reply = "[AI 服务异常，请稍后再试]";
            }

            ChatMessage aiMessage = new ChatMessage();
            aiMessage.setSenderId(0);
            aiMessage.setReceiverId(senderId);
            aiMessage.setContent(reply);
            aiMessage.setSendTime(new Date());
            chatMessageMapper.insertMessage(aiMessage);

            ChatSession session = chatSessionMapper.getSession(senderId, 0);
            if (session == null) {
                session = new ChatSession();
                session.setUserId1(senderId);
                session.setUserId2(0);
                chatSessionMapper.insertSession(session);
            }
            chatSessionMapper.updateLastMessage(session.getId(), aiMessage.getId());

            ChatWebSocket.sendMessageToUser(senderId, aiMessage);
            return;
        }

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setSenderId(senderId);
        chatMessage.setReceiverId(receiverId);
        chatMessage.setContent(content);
        chatMessageMapper.insertMessage(chatMessage);

        // 获取或新建会话
        ChatSession session = chatSessionMapper.getSession(senderId, receiverId);
        if (session == null) {
            session = new ChatSession();
            session.setUserId1(senderId);
            session.setUserId2(receiverId);
            chatSessionMapper.insertSession(session);
        }
        // 更新会话的最后一条消息
        chatSessionMapper.updateLastMessage(session.getId(), chatMessage.getId());
        // 通过WebSocket推送消息给接收方
        ChatWebSocket.sendMessageToUser(receiverId, chatMessage);
    }

    @Override
    public void markAllAsRead(Integer userId, Integer otherUserId) {
        chatMessageMapper.markAllAsRead(userId, otherUserId);
    }

    @Override
    public Integer getUnreadCount(Integer userId, Integer otherUserId) {
        Integer count=chatMessageMapper.getUnreadCount(userId, otherUserId);
        return count;
    }

    @Override
    public Integer getAllUnreadCount(Integer userId) {
        Integer count=chatMessageMapper.getAllUnreadCount(userId);
        return count;
    }

    @Override
    public List<ChatSessionWithUser> getSessions(Integer userId) {
        List<ChatSessionWithUser> sessions=chatMessageMapper.getSessions(userId);
        return sessions;
    }

}
