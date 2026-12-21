package com.godavariskitchen.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.StaffShiftAttendance;
import com.godavariskitchen.enums.AttendanceStatus;

@Repository
public interface StaffShiftAttendanceRepository extends JpaRepository<StaffShiftAttendance, Long> {

    List<StaffShiftAttendance> findByShiftDateOrderByShiftTypeAscStaffNameAsc(LocalDate shiftDate);

    List<StaffShiftAttendance> findByShiftDateBetweenOrderByShiftDateDesc(LocalDate start, LocalDate end);

    long countByShiftDateAndStatus(LocalDate shiftDate, AttendanceStatus status);
}