package com.godavariskitchen.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.godavariskitchen.entity.StaffShiftAttendance;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffAttendanceShiftResponse {
    private LocalDate date;
    private int totalScheduledStaff;
    private long presentStaffCount;
    private long absentOrOnLeaveCount;
    private List<StaffShiftAttendance> shiftRoster;
    private Map<String, Long> activeKitchenChefWorkload;
}