package com.yupi.yupicturebackend.manager.websocket.disruptor;

import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.dsl.Disruptor;
import com.yupi.yupicturebackend.manager.websocket.model.PictureEditRequestMessage;
import com.yupi.yupicturebackend.model.entity.User;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

@Component
public class PictureEditEventProducer {

    @Resource
    private Disruptor<PictureEditEvent> pictureEditEventDisruptor;

    public void publishEvent(PictureEditRequestMessage requestMessage, WebSocketSession session,
                             User user, Long pictureId) {
        RingBuffer<PictureEditEvent> ringBuffer = pictureEditEventDisruptor.getRingBuffer();
        ringBuffer.publishEvent((event, sequence) -> {
            event.setSession(session);
            event.setPictureEditRequestMessage(requestMessage);
            event.setUser(user);
            event.setPictureId(pictureId);
        });
    }

    @PreDestroy
    public void close() {
        pictureEditEventDisruptor.shutdown();
    }
}
