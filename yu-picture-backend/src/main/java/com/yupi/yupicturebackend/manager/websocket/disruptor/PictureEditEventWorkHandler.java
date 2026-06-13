package com.yupi.yupicturebackend.manager.websocket.disruptor;

import cn.hutool.json.JSONUtil;
import com.lmax.disruptor.WorkHandler;
import com.yupi.yupicturebackend.manager.websocket.PictureEditHandler;
import com.yupi.yupicturebackend.manager.websocket.model.PictureEditMessageTypeEnum;
import com.yupi.yupicturebackend.manager.websocket.model.PictureEditRequestMessage;
import com.yupi.yupicturebackend.manager.websocket.model.PictureEditResponseMessage;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * Consumes picture editing events from the Disruptor queue.
 */
@Component
public class PictureEditEventWorkHandler implements WorkHandler<PictureEditEvent> {

    @Resource
    @Lazy
    private PictureEditHandler pictureEditHandler;

    @Resource
    private UserService userService;

    @Override
    public void onEvent(PictureEditEvent event) throws Exception {
        try {
            PictureEditRequestMessage requestMessage = event.getPictureEditRequestMessage();
            WebSocketSession session = event.getSession();
            User user = event.getUser();
            Long pictureId = event.getPictureId();
            PictureEditMessageTypeEnum messageType =
                    PictureEditMessageTypeEnum.getEnumByValue(requestMessage.getType());
            if (messageType == null) {
                sendErrorMessage(session, user, "Unsupported message type");
                return;
            }
            switch (messageType) {
                case ENTER_EDIT -> pictureEditHandler.handleEnterEditMessage(requestMessage, session, user, pictureId);
                case EDIT_ACTION -> pictureEditHandler.handleEditActionMessage(requestMessage, session, user, pictureId);
                case EDIT_STATE -> pictureEditHandler.handleEditStateMessage(requestMessage, session, user, pictureId);
                case EXIT_EDIT -> pictureEditHandler.handleExitEditMessage(requestMessage, session, user, pictureId);
                default -> sendErrorMessage(session, user, "Unsupported message type");
            }
        } finally {
            event.clear();
        }
    }

    private void sendErrorMessage(WebSocketSession session, User user, String message) throws Exception {
        PictureEditResponseMessage responseMessage = new PictureEditResponseMessage();
        responseMessage.setType(PictureEditMessageTypeEnum.ERROR.getValue());
        responseMessage.setMessage(message);
        responseMessage.setUser(userService.getUserVO(user));
        session.sendMessage(new TextMessage(JSONUtil.toJsonStr(responseMessage)));
    }
}
