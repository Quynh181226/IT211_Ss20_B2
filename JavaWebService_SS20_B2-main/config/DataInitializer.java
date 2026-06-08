package com.example.demo.config;

import com.example.demo.model.*;
import com.example.demo.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Set;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initGalleryDatabase(
            AccountRepository accountRepository,
            RoleRepository roleRepository,
            ArtworkRepository artworkRepository) {
        return args -> {
            if (roleRepository.count() == 0) {
                BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

                Role adminRole = Role.builder().roleName("ROLE_ADMIN").build();
                Role artistRole = Role.builder().roleName("ROLE_ARTIST").build();
                roleRepository.save(adminRole);
                roleRepository.save(artistRole);

                Account adminAcc = Account.builder()
                        .username("curator_admin")
                        .password(encoder.encode("11111111"))
                        .isActive(true)
                        .roles(Set.of(adminRole))
                        .build();

                Account artistVanGogh = Account.builder()
                        .username("vincent_vangogh")
                        .password(encoder.encode("11111111"))
                        .isActive(true)
                        .roles(Set.of(artistRole))
                        .build();

                Account artistDaVinci = Account.builder()
                        .username("leonardo_davinci")
                        .password(encoder.encode("11111111"))
                        .isActive(true)
                        .roles(Set.of(artistRole))
                        .build();

                accountRepository.save(adminAcc);
                accountRepository.save(artistVanGogh);
                accountRepository.save(artistDaVinci);

                Artwork art1 = Artwork.builder()
                        .title("The Starry Night")
                        .description("Buc tranh dem day sao tieng tam")
                        .isPublished(true)
                        .owner(artistVanGogh)
                        .build();

                Artwork art2 = Artwork.builder()
                        .title("Van Gogh Private Sketch")
                        .description("Phac thao phat hoa chua cong bo cua Van Gogh")
                        .isPublished(false)
                        .owner(artistVanGogh)
                        .build();

                Artwork art3 = Artwork.builder()
                        .title("Mona Lisa")
                        .description("Kiet tac nu cuoi bi an")
                        .isPublished(true)
                        .owner(artistDaVinci)
                        .build();

                Artwork art4 = Artwork.builder()
                        .title("Da Vinci Secret Weapon Invention")
                        .description("Ban ve vu khi bi mat cua Da Vinci")
                        .isPublished(false)
                        .owner(artistDaVinci)
                        .build();

                artworkRepository.save(art1);
                artworkRepository.save(art2);
                artworkRepository.save(art3);
                artworkRepository.save(art4);

                System.out.println(">>> [HỆ THỐNG GALLERY] Đã tự động chèn dữ liệu mẫu thành công!");
            }
        };
    }
}