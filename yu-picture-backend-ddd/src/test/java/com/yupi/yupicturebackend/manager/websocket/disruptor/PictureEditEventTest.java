package com.yupi.yupicturebackend.manager.websocket.disruptor;

import com.yupi.cnbluepicture.shared.websocket.disruptor.PictureEditEvent;
import com.yupi.cnbluepicture.shared.websocket.model.PictureEditRequestMessage;
import com.yupi.cnbluepicture.domain.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.WebSocketSession;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

class PictureEditEventTest {

    @Test
    void clearReleasesReferencesHeldByRingBuffer() {
        PictureEditEvent event = new PictureEditEvent();
        event.setPictureEditRequestMessage(new PictureEditRequestMessage());
        event.setSession(mock(WebSocketSession.class));
        event.setUser(new User());
        event.setPictureId(1L);

        event.clear();

        assertNull(event.getPictureEditRequestMessage());
        assertNull(event.getSession());
        assertNull(event.getUser());
        assertNull(event.getPictureId());
    }
}
