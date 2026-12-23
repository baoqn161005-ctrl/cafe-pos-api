package com.cafepos.demo.repository;

// File: repository/ShiftRepository.java
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cafepos.demo.entity.Shift;
import com.cafepos.demo.entity.ShiftStatus;
import com.cafepos.demo.entity.ShiftType;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    @Query("SELECT s FROM Shift s JOIN FETCH s.user WHERE s.status = :status")
    Optional<Shift> findFirstByStatusWithUser(@Param("status") ShiftStatus status);

    @Query("SELECT s FROM Shift s JOIN FETCH s.user WHERE s.id = :id")
    Optional<Shift> findByIdWithUser(@Param("id") Long id);

    boolean existsByShiftDateAndShiftType(LocalDate shiftDate, ShiftType shiftType);

    @Query("SELECT s FROM Shift s JOIN FETCH s.user ORDER BY s.shiftDate DESC, s.openedAt DESC")
    List<Shift> findAllWithUser();

    @Query("SELECT s FROM Shift s JOIN FETCH s.user WHERE s.shiftDate = :shiftDate ORDER BY s.openedAt DESC")
    List<Shift> findByDateWithUser(@Param("shiftDate") LocalDate shiftDate);

    @Query("SELECT s FROM Shift s JOIN FETCH s.user WHERE s.shiftType = :shiftType ORDER BY s.shiftDate DESC, s.openedAt DESC")
    List<Shift> findByTypeWithUser(@Param("shiftType") ShiftType shiftType);

    @Query("SELECT s FROM Shift s JOIN FETCH s.user WHERE s.shiftDate = :shiftDate AND s.shiftType = :shiftType ORDER BY s.openedAt DESC")
    List<Shift> findByDateAndTypeWithUser(
        @Param("shiftDate") LocalDate shiftDate,
        @Param("shiftType") ShiftType shiftType
    );
}
