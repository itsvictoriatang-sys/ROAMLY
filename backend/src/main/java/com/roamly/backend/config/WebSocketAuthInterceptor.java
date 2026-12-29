package com.roamly.backend.config;

import com.roamly.backend.security.JwtService;
import com.roamly.backend.repository.TripMemberRepository;
import com.roamly.backend.repository.UserRepository;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final TripMemberRepository tripMemberRepository;
    private final UserRepository userRepository;

    private static final Pattern TRIP_TOPIC_PATTERN =
            Pattern.compile("^/topic/trips/([0-9]+)/itinerary$");

    public WebSocketAuthInterceptor(
            JwtService jwtService,
            TripMemberRepository tripMemberRepository,
            UserRepository userRepository) {

        this.jwtService = jwtService;
        this.tripMemberRepository = tripMemberRepository;
        this.userRepository = userRepository;
    }

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class);

        if (accessor == null) {
            throw new AccessDeniedException(
                    "Invalid WebSocket message");
        }

        StompCommand command = accessor.getCommand();

        if (StompCommand.CONNECT.equals(command)
                || StompCommand.STOMP.equals(command)) {

            authenticateConnection(accessor);

        } else if (StompCommand.SUBSCRIBE.equals(command)) {

            authorizeSubscription(accessor);

        } else if (StompCommand.SEND.equals(command)) {

            throw new AccessDeniedException(
                    "Client messages are not allowed");

        } else if (StompCommand.UNSUBSCRIBE.equals(command)) {

            if (accessor.getUser() == null) {
                throw new AccessDeniedException(
                        "Authentication required");
            }

        } else if (command != null
                && !StompCommand.DISCONNECT.equals(command)) {

            throw new AccessDeniedException(
                    "Unsupported STOMP command");
        }

        return message;
    }

    private void authenticateConnection(
            StompHeaderAccessor accessor) {

        String authorization =
                accessor.getFirstNativeHeader("Authorization");

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {

            throw new AccessDeniedException(
                    "Missing JWT token");
        }

        String token = authorization.substring(7);

        if (!jwtService.isTokenValid(token)) {

            throw new AccessDeniedException(
                    "Invalid or expired JWT token");
        }

        String email = jwtService.extractEmail(token);

        if (email == null
                || !userRepository.existsByEmail(email)) {

            throw new AccessDeniedException(
                    "User not found");
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        email,
                        null,
                        List.of());

        accessor.setUser(authentication);
    }

    private void authorizeSubscription(
            StompHeaderAccessor accessor) {

        Principal user = accessor.getUser();

        if (user == null) {

            throw new AccessDeniedException(
                    "Authentication required");
        }

        String destination = accessor.getDestination();

        if (destination == null) {

            throw new AccessDeniedException(
                    "Missing subscription destination");
        }

        Matcher matcher =
                TRIP_TOPIC_PATTERN.matcher(destination);

        if (!matcher.matches()) {

            throw new AccessDeniedException(
                    "Invalid subscription destination");
        }

        Long tripId;

        try {
            tripId = Long.parseLong(matcher.group(1));
        } catch (NumberFormatException ex) {
            throw new AccessDeniedException(
                    "Invalid trip ID");
        }

        String email = user.getName();

        boolean isMember =
                tripMemberRepository
                        .existsByTripIdAndUserEmail(
                                tripId,
                                email);

        if (!isMember) {

            throw new AccessDeniedException(
                    "You do not have access to this trip");
        }
    }
}