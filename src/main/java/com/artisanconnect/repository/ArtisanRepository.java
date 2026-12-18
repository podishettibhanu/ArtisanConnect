package com.artisanconnect.repository;

import com.artisanconnect.entity.Artisan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ArtisanRepository extends JpaRepository<Artisan, Long> {
    Optional<Artisan> findByUserId(Long userId);
    Optional<Artisan> findByUserEmail(String email);
}
