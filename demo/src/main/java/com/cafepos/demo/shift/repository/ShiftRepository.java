package com.cafepos.demo.shift.repository;

import com.cafepos.demo.shift.entity.Shift;
import com.cafepos.demo.shift.entity.ShiftStatus;
import com.cafepos.demo.shift.entity.ShiftType;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// File: repository/ShiftRepository.java
public interface ShiftRepository extends JpaRepository<Shift, Long> {

    @Query("SELECT s FROM Shift s JOIN FETCH s.user WHERE s.status = :status")
    Optional<Shift> findFirstByStatusWithUser(@Param("status") ShiftStatus status);

    @Query("SELECT s FROM Shift s JOIN FETCH s.user WHERE s.id = :id")
    Optional<Shift> findByIdWithUser(@Param("id") Long id);

    @Query("""
        SELECT COALESCE(MAX(s.sessionNumber), 0)
        FROM Shift s
        WHERE s.shiftDate = :shiftDate AND s.shiftType = :shiftType
    """)
    int findMaxSessionNumber(
        @Param("shiftDate") LocalDate shiftDate,
        @Param("shiftType") ShiftType shiftType
    );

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

    @Query("SELECT s.id FROM Shift s WHERE s.status = :status ORDER BY s.id ASC")
    List<Long> findIdsByStatus(@Param("status") ShiftStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Shift s JOIN FETCH s.user WHERE s.id = :id")
    Optional<Shift> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT s FROM Shift s JOIN FETCH s.user
        WHERE s.status = :closedStatus
        AND s.shiftDate BETWEEN :fromDate AND :toDate
        ORDER BY s.shiftDate ASC, s.openedAt ASC
    """)
    List<Shift> findClosedInDateRange(
        @Param("closedStatus") ShiftStatus closedStatus,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate
    );
}
