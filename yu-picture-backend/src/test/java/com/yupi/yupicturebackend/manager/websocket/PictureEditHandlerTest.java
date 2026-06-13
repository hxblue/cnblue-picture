package com.yupi.yupicturebackend.manager.websocket;

import cn.hutool.json.JSONUtil;
import com.yupi.yupicturebackend.manager.websocket.model.PictureEditActionEnum;
import com.yupi.yupicturebackend.manager.websocket.model.PictureEditMessageTypeEnum;
import com.yupi.yupicturebackend.manager.websocket.model.PictureEditRequestMessage;
import com.yupi.yupicturebackend.manager.websocket.model.PictureEditState;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.vo.UserVO;
import com.yupi.yupicturebackend.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PictureEditHandlerTest {

    private PictureEditHandler handler;

    @BeforeEach
    void setUp() {
        UserService userService = mock(UserService.class);
        when(userService.getUserVO(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            UserVO userVO = new UserVO();
            userVO.setId(user.getId());
            userVO.setUserName(user.getUserName());
            return userVO;
        });
        handler = new PictureEditHandler();
        ReflectionTestUtils.setField(handler, "userService", userService);
    }

    @Test
    void lateJoiningSessionReceivesCurrentEditorState() throws Exception {
        User editor = user(1L, "editor");
        List<String> editorMessages = new ArrayList<>();
        WebSocketSession editorSession = session(editor, editorMessages);
        handler.afterConnectionEstablished(editorSession);
        handler.handleEnterEditMessage(null, editorSession, editor, 10L);
        PictureEditRequestMessage stateMessage = new PictureEditRequestMessage();
        stateMessage.setType(PictureEditMessageTypeEnum.EDIT_STATE.getValue());
        PictureEditState editState = new PictureEditState();
        editState.setCropW(320D);
        editState.setCropH(180D);
        stateMessage.setEditState(editState);
        handler.handleEditStateMessage(stateMessage, editorSession, editor, 10L);

        List<String> observerMessages = new ArrayList<>();
        WebSocketSession observerSession = session(user(2L, "observer"), observerMessages);
        handler.afterConnectionEstablished(observerSession);

        assertTrue(hasMessage(observerMessages, PictureEditMessageTypeEnum.ENTER_EDIT.getValue(), false));
        assertTrue(hasMessage(observerMessages, PictureEditMessageTypeEnum.EDIT_STATE.getValue(), null));
    }

    @Test
    void editLockBelongsToOneSessionEvenForSameUser() throws Exception {
        User user = user(1L, "same-user");
        List<String> ownerMessages = new ArrayList<>();
        List<String> secondSessionMessages = new ArrayList<>();
        WebSocketSession ownerSession = session(user, ownerMessages);
        WebSocketSession secondSession = session(user, secondSessionMessages);
        handler.afterConnectionEstablished(ownerSession);
        handler.afterConnectionEstablished(secondSession);

        ownerMessages.clear();
        secondSessionMessages.clear();
        handler.handleEnterEditMessage(null, ownerSession, user, 10L);

        assertTrue(hasMessage(ownerMessages, PictureEditMessageTypeEnum.ENTER_EDIT.getValue(), true));
        assertTrue(hasMessage(secondSessionMessages, PictureEditMessageTypeEnum.ENTER_EDIT.getValue(), false));

        ownerMessages.clear();
        secondSessionMessages.clear();
        PictureEditRequestMessage action = new PictureEditRequestMessage();
        action.setType(PictureEditMessageTypeEnum.EDIT_ACTION.getValue());
        action.setEditAction(PictureEditActionEnum.ROTATE_LEFT.getValue());
        handler.handleEditActionMessage(action, secondSession, user, 10L);
        assertFalse(hasMessage(ownerMessages, PictureEditMessageTypeEnum.EDIT_ACTION.getValue(), null));

        handler.handleEditActionMessage(action, ownerSession, user, 10L);
        assertTrue(hasMessage(secondSessionMessages, PictureEditMessageTypeEnum.EDIT_ACTION.getValue(), null));
    }

    private WebSocketSession session(User user, List<String> messages) throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("user", user);
        attributes.put("pictureId", 10L);
        when(session.getAttributes()).thenReturn(attributes);
        when(session.isOpen()).thenReturn(true);
        doAnswer(invocation -> {
            WebSocketMessage<?> message = invocation.getArgument(0);
            messages.add(((TextMessage) message).getPayload());
            return null;
        }).when(session).sendMessage(any(WebSocketMessage.class));
        return session;
    }

    private User user(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setUserName(name);
        return user;
    }

    private boolean hasMessage(List<String> messages, String type, Boolean editingOwner) {
        return messages.stream().map(JSONUtil::parseObj).anyMatch(message ->
                type.equals(message.getStr("type"))
                        && (editingOwner == null || editingOwner.equals(message.getBool("editingOwner"))));
    }
}
