package com.dropmate.backend.config;

import com.dropmate.backend.repository.BookingRepository;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.config.*;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final JwtDecoder decoder;
    private final BookingRepository bookings;
    @org.springframework.beans.factory.annotation.Autowired
    private com.dropmate.backend.repository.UserRepository users;
    public WebSocketConfig(JwtDecoder decoder, BookingRepository bookings) {
        this.decoder = decoder;
        this.bookings = bookings;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor h = StompHeaderAccessor.wrap(message);
                if (h.getCommand() == StompCommand.SEND) {   // browsers can't post fake updates
                    throw new IllegalArgumentException("Not allowed");
                }
                if (h.getCommand() == StompCommand.SUBSCRIBE) {
                    String topic = h.getDestination();
                    if (!topic.matches("/topic/parcel/\\d+")) throw new IllegalArgumentException("Bad topic");
                    Long user = Long.valueOf(decoder.decode(h.getFirstNativeHeader("token")).getSubject());
                    var b = bookings.findById(Long.valueOf(topic.substring(14))).orElseThrow();
                                        boolean receiver = users.findById(user).orElseThrow()
                            .getEmail().equalsIgnoreCase(b.getReceiverEmail());
                    if (!user.equals(b.getSender().getId())
                            && !user.equals(b.getTrip().getTraveler().getId()) && !receiver) {
                        throw new IllegalArgumentException("Not your parcel");
                    }
                }
                return message;
            }
        });
    }
}
