package com.mywebsite.backend.security;

import com.mywebsite.backend.repository.BoardRepository;
import com.mywebsite.backend.repository.UserRepository;
import com.mywebsite.backend.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

import java.security.Principal;

@Component
@RequiredArgsConstructor
public class StompChannelInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final UserRepository userRepository;
    private final BoardRepository boardRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) return message;

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            handleConnect(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            handleSubscribe(accessor);
        }

        return message;
    }

    private void handleConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new MessageDeliveryException("Missing Authorization header");
        }
        String token = authHeader.substring(7);
        try {
            String email = jwtService.extractUsername(token);
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            if (!jwtService.isTokenValid(token, userDetails)) {
                throw new MessageDeliveryException("Invalid JWT token");
            }
            accessor.setUser(new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities()));
        } catch (MessageDeliveryException e) {
            throw e;
        } catch (Exception e) {
            throw new MessageDeliveryException("Authentication failed");
        }
    }

    private void handleSubscribe(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null || !destination.startsWith("/topic/boards/")) return;

        Principal principal = accessor.getUser();
        if (principal == null) {
            throw new MessageDeliveryException("Not authenticated");
        }

        try {
            Long boardId = Long.parseLong(destination.substring("/topic/boards/".length()));
            User user = userRepository.findByEmail(principal.getName())
                    .orElseThrow(() -> new MessageDeliveryException("User not found"));
            boardRepository.findByIdAndProjectOwner(boardId, user)
                    .orElseThrow(() -> new MessageDeliveryException("Access denied to board " + boardId));
        } catch (NumberFormatException e) {
            throw new MessageDeliveryException("Invalid board destination");
        } catch (MessageDeliveryException e) {
            throw e;
        }
    }
}
