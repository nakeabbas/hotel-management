package com.hotelmanagement.config;

import com.hotelmanagement.room.Room;
import com.hotelmanagement.room.RoomRepository;
import com.hotelmanagement.room.RoomType;
import com.hotelmanagement.security.AppUser;
import com.hotelmanagement.security.AppUserRepository;
import com.hotelmanagement.security.Role;
import java.math.BigDecimal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Local-development seed data. Never runs outside the {@code dev} profile, so a production database
 * can never be seeded with demo rooms or a default admin password.
 */
@Slf4j
@Component
@Profile("dev")
public class DataInitializer implements ApplicationRunner {

    private final AppUserRepository userRepository;
    private final RoomRepository roomRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;

    public DataInitializer(
            AppUserRepository userRepository,
            RoomRepository roomRepository,
            PasswordEncoder passwordEncoder,
            AppProperties properties) {
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedAdmin();
        seedRooms();
    }

    private void seedAdmin() {
        AppProperties.BootstrapAdmin admin = properties.security().bootstrapAdmin();
        if (!admin.enabled() || admin.email() == null || userRepository.existsByEmailIgnoreCase(admin.email())) {
            return;
        }
        userRepository.save(new AppUser(
                admin.email(), passwordEncoder.encode(admin.password()), admin.fullName(), Role.ADMIN));
        log.warn("Created bootstrap admin {}. Change its password before using this data for anything real.",
                admin.email());
    }

    private void seedRooms() {
        if (roomRepository.count() > 0) {
            return;
        }
        for (int floor = 1; floor <= 3; floor++) {
            for (int index = 1; index <= 6; index++) {
                RoomType type = index <= 3 ? RoomType.SINGLE : index <= 5 ? RoomType.DOUBLE : RoomType.SUITE;
                roomRepository.save(new Room(
                        "%d%02d".formatted(floor, index), floor, type, type.defaultNightlyRate()));
            }
        }
        roomRepository.save(new Room("401", 4, RoomType.FAMILY, new BigDecimal("300.00")));
        log.info("Seeded {} demo rooms", roomRepository.count());
    }
}
