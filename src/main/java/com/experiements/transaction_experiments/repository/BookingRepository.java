package com.experiements.transaction_experiments.repository;

import com.experiements.transaction_experiments.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("SELECT b FROM Booking b WHERE b.roomName = :roomName AND b.startTime < :endTime AND b.endTime > :startTime")
    List<Booking> findOverlappingBookings(@Param("roomName") String roomName,
            @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
}
