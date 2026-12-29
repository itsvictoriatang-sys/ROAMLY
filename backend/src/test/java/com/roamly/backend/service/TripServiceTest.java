package com.roamly.backend.service;

import com.roamly.backend.entity.*;
import com.roamly.backend.exception.*;
import com.roamly.backend.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripServiceTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private TripMemberRepository tripMemberRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TripService tripService;

    private User alice;
    private User bob;
    private Trip trip;
    private TripMember ownerMembership;

    private static final String ALICE = "alice@example.com";
    private static final String BOB = "bob@example.com";

    private static final Long TRIP_ID = 1L;

    private static final LocalDate START_DATE =
            LocalDate.of(2027, 1, 10);

    private static final LocalDate END_DATE =
            LocalDate.of(2027, 1, 15);

    @BeforeEach
    void setUp() {

        alice = User.builder()
                .id(1L)
                .email(ALICE)
                .displayName("Alice")
                .build();

        bob = User.builder()
                .id(2L)
                .email(BOB)
                .displayName("Bob")
                .build();

        trip = Trip.builder()
                .id(TRIP_ID)
                .name("Seattle Trip")
                .destination("Seattle")
                .startDate(START_DATE)
                .endDate(END_DATE)
                .build();

        ownerMembership = TripMember.builder()
                .trip(trip)
                .user(alice)
                .role(TripRole.OWNER)
                .build();
    }

    @Test
    void createTripSuccessfully() {

        when(userRepository.findByEmail(ALICE))
                .thenReturn(Optional.of(alice));

        when(tripRepository.save(any(Trip.class)))
                .thenAnswer(invocation -> {

                    Trip saved = invocation.getArgument(0);
                    saved.setId(TRIP_ID);
                    return saved;
                });

        Trip result = tripService.createTrip(
                "Seattle Trip",
                "Seattle",
                START_DATE,
                END_DATE,
                ALICE
        );

        assertEquals(TRIP_ID, result.getId());
        assertEquals("Seattle Trip", result.getName());
        assertEquals("Seattle", result.getDestination());

        ArgumentCaptor<TripMember> captor =
                ArgumentCaptor.forClass(TripMember.class);

        verify(tripMemberRepository).save(captor.capture());

        TripMember membership = captor.getValue();

        assertEquals(TripRole.OWNER, membership.getRole());
        assertEquals(alice, membership.getUser());
        assertEquals(result, membership.getTrip());
    }

    @Test
    void rejectInvalidTripDates() {

        assertThrows(
                InvalidTripDateException.class,
                () -> tripService.createTrip(
                        "Invalid Trip",
                        "Seattle",
                        END_DATE,
                        START_DATE,
                        ALICE
                )
        );

        verifyNoInteractions(
                tripRepository,
                tripMemberRepository,
                userRepository
        );
    }

    @Test
    void rejectUnknownCreator() {

        when(userRepository.findByEmail(ALICE))
                .thenReturn(Optional.empty());

        assertThrows(
                UserNotFoundException.class,
                () -> tripService.createTrip(
                        "Seattle Trip",
                        "Seattle",
                        START_DATE,
                        END_DATE,
                        ALICE
                )
        );

        verifyNoInteractions(
                tripRepository,
                tripMemberRepository
        );
    }

    @Test
    void getTripsForUserSuccessfully() {

        when(tripMemberRepository.findByUserEmail(ALICE))
                .thenReturn(List.of(ownerMembership));

        List<Trip> result =
                tripService.getTripsForUser(ALICE);

        assertEquals(1, result.size());
        assertEquals(TRIP_ID, result.get(0).getId());
    }

    @Test
    void addMemberSuccessfully() {

        mockOwnerAccess();

        when(tripMemberRepository
                .existsByTripIdAndUserEmail(TRIP_ID, BOB))
                .thenReturn(false);

        when(userRepository.findByEmail(BOB))
                .thenReturn(Optional.of(bob));

        when(tripMemberRepository.save(any(TripMember.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        TripMember result = tripService.addMember(
                TRIP_ID,
                BOB,
                TripRole.EDITOR,
                ALICE
        );

        assertEquals(TripRole.EDITOR, result.getRole());
        assertEquals(bob, result.getUser());
        assertEquals(trip, result.getTrip());
    }

    @Test
    void rejectNonOwnerAddingMember() {

        ownerMembership.setRole(TripRole.EDITOR);

        mockOwnerAccess();

        assertThrows(
                ForbiddenTripActionException.class,
                () -> tripService.addMember(
                        TRIP_ID,
                        BOB,
                        TripRole.VIEWER,
                        ALICE
                )
        );

        verify(tripMemberRepository, never())
                .save(any(TripMember.class));
    }

    @Test
    void rejectAddingAnotherOwner() {

        mockOwnerAccess();

        assertThrows(
                InvalidTripRoleException.class,
                () -> tripService.addMember(
                        TRIP_ID,
                        BOB,
                        TripRole.OWNER,
                        ALICE
                )
        );

        verify(tripMemberRepository, never())
                .save(any(TripMember.class));
    }

    @Test
    void rejectDuplicateMembership() {

        mockOwnerAccess();

        when(tripMemberRepository
                .existsByTripIdAndUserEmail(TRIP_ID, BOB))
                .thenReturn(true);

        assertThrows(
                TripMemberAlreadyExistsException.class,
                () -> tripService.addMember(
                        TRIP_ID,
                        BOB,
                        TripRole.EDITOR,
                        ALICE
                )
        );

        verify(tripMemberRepository, never())
                .save(any(TripMember.class));
    }

    @Test
    void getTripMembersSuccessfully() {

        when(tripRepository.findById(TRIP_ID))
                .thenReturn(Optional.of(trip));

        when(tripMemberRepository
                .existsByTripIdAndUserEmail(TRIP_ID, ALICE))
                .thenReturn(true);

        when(tripMemberRepository.findByTripId(TRIP_ID))
                .thenReturn(List.of(ownerMembership));

        List<TripMember> result =
                tripService.getTripMembers(TRIP_ID, ALICE);

        assertEquals(1, result.size());
        assertEquals(TripRole.OWNER, result.get(0).getRole());
    }

    @Test
    void rejectNonMemberReadingTripMembers() {

        when(tripRepository.findById(TRIP_ID))
                .thenReturn(Optional.of(trip));

        when(tripMemberRepository
                .existsByTripIdAndUserEmail(TRIP_ID, BOB))
                .thenReturn(false);

        assertThrows(
                ForbiddenTripActionException.class,
                () -> tripService.getTripMembers(
                        TRIP_ID,
                        BOB
                )
        );

        verify(tripMemberRepository, never())
                .findByTripId(TRIP_ID);
    }

    private void mockOwnerAccess() {

        when(tripRepository.findById(TRIP_ID))
                .thenReturn(Optional.of(trip));

        when(tripMemberRepository
                .findByTripIdAndUserEmail(TRIP_ID, ALICE))
                .thenReturn(Optional.of(ownerMembership));
    }
}