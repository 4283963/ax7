package com.scenic.seckill.repository;

import com.scenic.seckill.entity.Attraction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AttractionRepository extends JpaRepository<Attraction, Long> {

    Optional<Attraction> findByCode(String code);
}
