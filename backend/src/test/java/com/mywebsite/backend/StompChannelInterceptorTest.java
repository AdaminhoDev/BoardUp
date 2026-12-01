package com.mywebsite.backend;

import com.mywebsite.backend.model.Board;
import com.mywebsite.backend.model.User;
import com.mywebsite.backend.repository.BoardRepository;
import com.mywebsite.backend.repository.UserRepository;
import com.mywebsite.backend.security.JwtService;
import com.mywebsite.backend.security.StompChannelInterceptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StompChannelInterceptorTest {

    @Mock JwtService jwtService;
    @Mock UserDetailsService userDetailsService;
    @Mock UserRepository userRepository;
    @Mock BoardRepository boardRepository;
    @Mock MessageChannel channel;

    @InjectMocks StompChannelInterceptor interceptor;

    private UserDetails mockUserDetails;
    private Authentication mockAuth;

    @BeforeEach
    void setUp() {
        mockUserDetails = org.springframework.security.core.userdetails.User
                .withUsername("user@test.com")
                .password("pass")
                .authorities(List.of())
                .build();
        mockAuth = new UsernamePasswordAuthenticationToken(mockUserDetails, null, List.of());
    }

    // --- CONNECT ---

    @Test
    void connect_validToken_passes() {
        when(jwtService.extractUsername("valid-token")).thenReturn("user@test.com");
        when(userDetailsService.loadUserByUsername("user@test.com")).thenReturn(mockUserDetails);
        when(jwtService.isTokenValid("valid-token", mockUserDetails)).thenReturn(true);

        assertDoesNotThrow(() -> interceptor.preSend(connectMessage("Bearer valid-token"), channel));
    }

    @Test
    void connect_missingToken_throws() {
        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage(null), channel));
    }

    @Test
    void connect_invalidToken_throws() {
        when(jwtService.extractUsername("bad-token")).thenReturn("user@test.com");
        when(userDetailsService.loadUserByUsername("user@test.com")).thenReturn(mockUserDetails);
        when(jwtService.isTokenValid("bad-token", mockUserDetails)).thenReturn(false);

        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage("Bearer bad-token"), channel));
    }

    // --- SUBSCRIBE ---

    @Test
    void subscribe_ownedBoard_passes() {
        User user = User.builder().id(1L).email("user@test.com").displayName("U").password("p").build();
        Board board = Board.builder().id(1L).name("B").build();

        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(boardRepository.findByIdAndProjectOwner(1L, user)).thenReturn(Optional.of(board));

        assertDoesNotThrow(() -> interceptor.preSend(subscribeMessage("/topic/boards/1", mockAuth), channel));
    }

    @Test
    void subscribe_unownedBoard_throws() {
        User user = User.builder().id(1L).email("user@test.com").displayName("U").password("p").build();

        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(boardRepository.findByIdAndProjectOwner(1L, user)).thenReturn(Optional.empty());

        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(subscribeMessage("/topic/boards/1", mockAuth), channel));
    }

    @Test
    void subscribe_noPrincipal_throws() {
        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(subscribeMessage("/topic/boards/1", null), channel));
    }

    // --- Helpers ---

    private Message<?> connectMessage(String authHeader) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        if (authHeader != null) {
            accessor.addNativeHeader("Authorization", authHeader);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private Message<?> subscribeMessage(String destination, Authentication auth) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(destination);
        if (auth != null) {
            accessor.setUser(auth);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
