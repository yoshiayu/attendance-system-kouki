package com.example.attendancesystem.service;

import com.example.attendancesystem.entity.Attendance;
import com.example.attendancesystem.entity.User;
import com.example.attendancesystem.repository.AttendanceRepository;
import com.example.attendancesystem.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// 講師向け：DBを起動せず、打刻の業務ルールを検証する。
class AttendanceServiceTest {
    private AttendanceRepository attendanceRepository;
    private AttendanceService service;
    private User user;

    @BeforeEach
    void setup() {
        attendanceRepository = mock(AttendanceRepository.class);
        service = new AttendanceService(attendanceRepository, mock(UserRepository.class));
        user = new User("社員A");
        user.setId(1L);
        when(attendanceRepository.findByUserAndRecordDate(eq(user), any(LocalDate.class)))
                .thenReturn(Optional.empty());
    }

    private Attendance existingAttendance() {
        Attendance attendance = new Attendance(user, LocalDate.now());
        attendance.setCheckInTime(LocalDateTime.now().minusHours(2));
        when(attendanceRepository.findByUserAndRecordDate(eq(user), any(LocalDate.class)))
                .thenReturn(Optional.of(attendance));
        return attendance;
    }

    @Test
    void checkInCreatesRecord() {
        assertNull(service.punch(user, "check_in"));
        ArgumentCaptor<Attendance> captor = ArgumentCaptor.forClass(Attendance.class);
        verify(attendanceRepository).save(captor.capture());
        assertSame(user, captor.getValue().getUser());
        assertNotNull(captor.getValue().getCheckInTime());
        assertEquals(captor.getValue().getCheckInTime().toLocalDate(), captor.getValue().getRecordDate());
        assertNull(captor.getValue().getCheckOutTime());
    }

    @Test
    void cannotCheckOutBeforeCheckIn() {
        assertNotNull(service.punch(user, "check_out"));
        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void duplicateCheckInDoesNotOverwriteTime() {
        Attendance attendance = existingAttendance();
        LocalDateTime before = attendance.getCheckInTime();
        assertNotNull(service.punch(user, "check_in"));
        assertEquals(before, attendance.getCheckInTime());
        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void breakStartThenEndThenCheckOut() {
        Attendance attendance = existingAttendance();
        assertNull(service.punch(user, "break_start"));
        assertNotNull(attendance.getBreakStartTime());
        assertNull(service.punch(user, "break_end"));
        assertNotNull(attendance.getBreakEndTime());
        assertNull(service.punch(user, "check_out"));
        assertNotNull(attendance.getCheckOutTime());
        verify(attendanceRepository, times(3)).save(attendance);
    }

    @Test
    void cannotEndBreakBeforeStart() {
        Attendance attendance = existingAttendance();
        assertNotNull(service.punch(user, "break_end"));
        assertNull(attendance.getBreakEndTime());
        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void cannotCheckOutDuringBreak() {
        Attendance attendance = existingAttendance();
        attendance.setBreakStartTime(LocalDateTime.now().minusMinutes(10));
        assertNotNull(service.punch(user, "check_out"));
        assertNull(attendance.getCheckOutTime());
        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void canCheckOutWithoutBreak() {
        Attendance attendance = existingAttendance();
        assertNull(service.punch(user, "check_out"));
        assertNotNull(attendance.getCheckOutTime());
        verify(attendanceRepository).save(attendance);
    }

    @Test
    void cannotPunchAfterCheckOut() {
        Attendance attendance = existingAttendance();
        attendance.setCheckOutTime(LocalDateTime.now());
        assertNotNull(service.punch(user, "break_start"));
        assertNull(attendance.getBreakStartTime());
        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void cannotTakeSecondBreak() {
        Attendance attendance = existingAttendance();
        attendance.setBreakStartTime(LocalDateTime.now().minusHours(1));
        attendance.setBreakEndTime(LocalDateTime.now().minusMinutes(30));
        assertNotNull(service.punch(user, "break_start"));
        assertNotNull(service.punch(user, "break_end"));
        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void rejectsUnknownType() {
        assertNotNull(service.punch(user, "invalid"));
        verify(attendanceRepository, never()).save(any());
    }
}
