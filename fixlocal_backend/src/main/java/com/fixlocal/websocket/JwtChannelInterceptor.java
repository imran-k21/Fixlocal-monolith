package com.fixlocal.websocket;

import com.fixlocal.model.Booking;
import com.fixlocal.model.User;
import com.fixlocal.repository.BookingRepository;
import com.fixlocal.repository.ConversationRepository;
import com.fixlocal.repository.UserRepository;
import com.fixlocal.security.JwtService;
import com.fixlocal.security.StompPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import java.security.Principal;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class JwtChannelInterceptor implements ChannelInterceptor {
    private static final String BEARER_PREFIX = "Bearer ";
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final ConversationRepository conversationRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String header = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
            if (header == null || !header.startsWith(BEARER_PREFIX)) {
                throw new MessageDeliveryException("A valid bearer token is required");
            }
            String email;
            try {
                email = jwtService.extractUsername(header.substring(BEARER_PREFIX.length()));
            } catch (RuntimeException ex) {
                throw new MessageDeliveryException("Invalid WebSocket token");
            }
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new MessageDeliveryException("Unknown WebSocket user"));
            if (user.isBlocked()) throw new MessageDeliveryException("Account is blocked");
            accessor.setUser(new StompPrincipal(user.getEmail()));
            return MessageBuilder.createMessage(message.getPayload(), accessor.getMessageHeaders());
        }

        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            Principal principal = accessor.getUser();
            if (principal == null) throw new MessageDeliveryException("Authenticated WebSocket session required");
            User user = userRepository.findByEmail(principal.getName())
                    .orElseThrow(() -> new MessageDeliveryException("Unknown WebSocket user"));
            if (user.isBlocked() || !isAllowedSubscription(user, accessor.getDestination())) {
                throw new MessageDeliveryException("Not authorized to subscribe to destination");
            }
        }
        return message;
    }

    private boolean isAllowedSubscription(User user, String destination) {
        if (destination == null) return false;
        String[] p = destination.split("/");
        if (p.length == 5 && "topic".equals(p[1]) && "bookings".equals(p[2]) && "location".equals(p[4])) {
            return bookingRepository.findById(p[3]).map(b -> isBookingParticipant(user, b)).orElse(false);
        }
        if (p.length == 4 && "topic".equals(p[1]) && "chat".equals(p[2])) {
            return conversationRepository.findById(p[3])
                    .map(c -> Objects.equals(user.getId(), c.getUserId())
                            || Objects.equals(user.getId(), c.getTradespersonId())).orElse(false);
        }
        if (p.length == 4 && "topic".equals(p[1]) && "notifications".equals(p[2])) {
            return Objects.equals(user.getId(), p[3]);
        }
        if (p.length == 4 && "topic".equals(p[1]) && "bookings".equals(p[2])) {
            return Objects.equals(user.getId(), p[3]);
        }
        if (p.length == 5 && "topic".equals(p[1]) && "bookings".equals(p[2])
                && "tradesperson".equals(p[3])) {
            return user.getRole() != null && "TRADESPERSON".equals(user.getRole().name())
                    && Objects.equals(user.getId(), p[4]);
        }
        return false;
    }

    private boolean isBookingParticipant(User user, Booking booking) {
        return Objects.equals(user.getId(), booking.getUserId())
                || Objects.equals(user.getId(), booking.getTradespersonId());
    }
}