package com.hotelmanagement.reservation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hotelmanagement.IntegrationTestBase;
import com.hotelmanagement.guest.Guest;
import com.hotelmanagement.guest.GuestRepository;
import com.hotelmanagement.room.Room;
import com.hotelmanagement.room.RoomRepository;
import com.hotelmanagement.room.RoomType;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * End-to-end through the web layer against a real MySQL (Flyway + Hibernate mappings).
 * <p>
 * {@code @Transactional} rolls each test back, so every test starts from the same Flyway-migrated
 * database. Without it the seed rows from one test survive into the next and the room number
 * (or email) unique constraints fail on the second test.
 */
@Transactional
class ReservationApiTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private GuestRepository guestRepository;

    private Long roomId;
    private Long guestId;

    @BeforeEach
    void setUp() {
        Room room = roomRepository.save(new Room("9001", 9, RoomType.DOUBLE, new BigDecimal("100.00")));
        Guest guest = guestRepository.save(
                new Guest("Grace", "Hopper", "grace-" + System.nanoTime() + "@example.com", null, null, null));
        roomId = room.getId();
        guestId = guest.getId();
    }

    @Test
    void rejectsAnonymousRequestsWithProblemJson() throws Exception {
        mockMvc.perform(get("/api/v1/rooms"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Authentication required"));
    }

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    void createsAReservationAndBlocksASecondOneForTheSameDates() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = checkIn.plusDays(2);
        String body = """
                {"roomId": %d, "guestId": %d, "checkIn": "%s", "checkOut": "%s", "guestCount": 2}
                """.formatted(roomId, guestId, checkIn, checkOut);

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(200.00));

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.rule").value("room-double-booked"));
    }

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    void allowsTheNextGuestToBookTheDepartureDay() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(20);
        String first = """
                {"roomId": %d, "guestId": %d, "checkIn": "%s", "checkOut": "%s", "guestCount": 1}
                """.formatted(roomId, guestId, checkIn, checkIn.plusDays(2));
        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON).content(first))
                .andExpect(status().isCreated());

        String second = """
                {"roomId": %d, "guestId": %d, "checkIn": "%s", "checkOut": "%s", "guestCount": 1}
                """.formatted(roomId, guestId, checkIn.plusDays(2), checkIn.plusDays(4));
        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON).content(second))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    void validationErrorsListEveryField() throws Exception {
        String body = """
                {"roomId": null, "guestId": null, "checkIn": null, "checkOut": null, "guestCount": 0}
                """;

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations").isArray())
                .andExpect(jsonPath("$.violations.length()").value(5));
    }

    @Test
    @WithMockUser(roles = "HOUSEKEEPING")
    void housekeepingCannotCreateReservations() throws Exception {
        String body = """
                {"roomId": %d, "guestId": %d, "checkIn": "%s", "checkOut": "%s", "guestCount": 1}
                """.formatted(roomId, guestId, LocalDate.now().plusDays(3), LocalDate.now().plusDays(4));

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }
}
