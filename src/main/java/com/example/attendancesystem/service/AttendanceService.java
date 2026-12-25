package com.example.attendancesystem.service;

import com.example.attendancesystem.entity.Attendance;
import com.example.attendancesystem.entity.User;
import com.example.attendancesystem.repository.AttendanceRepository;
import com.example.attendancesystem.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AttendanceService {
    private final AttendanceRepository attendanceRepository;
    private final UserRepository userRepository;

    @Autowired
    public AttendanceService(AttendanceRepository attendanceRepository, UserRepository userRepository) {
        this.attendanceRepository = attendanceRepository;
        this.userRepository = userRepository;
    }

    public List<User> getUsers() {
        return userRepository.findAllByOrderByIdAsc();
    }

    public User getUser(Long userId) {
        return userRepository.findById(userId).orElse(null);
    }

    public Attendance getTodayAttendance(User user) {
        return attendanceRepository.findByUserAndRecordDate(user, LocalDate.now()).orElse(null);
    }

    public List<Attendance> getUserAttendance(User user) {
        return attendanceRepository.findByUserOrderByRecordDateDesc(user);
    }

    public List<Attendance> getAllAttendance() {
        return attendanceRepository.findAllByOrderByRecordDateDescIdDesc();
    }

    // 正常な打刻だけDBに保存する。エラー時は理由を画面に返す。
    public String punch(User user, String type) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        Attendance attendance = attendanceRepository.findByUserAndRecordDate(user, today).orElse(null);

        if ("check_in".equals(type)) {
            if (attendance != null) {
                return "本日はすでに出勤しています。";
            }
            attendance = new Attendance(user, today);
            attendance.setCheckInTime(now);
        } else {
            if (!"break_start".equals(type) && !"break_end".equals(type) && !"check_out".equals(type)) {
                return "不正な打刻種別です。";
            }
            if (attendance == null || attendance.getCheckInTime() == null) {
                return "先に出勤してください。";
            }
            if (attendance.getCheckOutTime() != null) {
                return "本日はすでに退勤しています。";
            }

            if ("break_start".equals(type)) {
                if (attendance.getBreakStartTime() != null) {
                    return "本日の休憩はすでに開始しています。";
                }
                attendance.setBreakStartTime(now);
            } else if ("break_end".equals(type)) {
                if (attendance.getBreakStartTime() == null) {
                    return "先に休憩を開始してください。";
                }
                if (attendance.getBreakEndTime() != null) {
                    return "本日の休憩はすでに終了しています。";
                }
                attendance.setBreakEndTime(now);
            } else if ("check_out".equals(type)) {
                if (attendance.getBreakStartTime() != null && attendance.getBreakEndTime() == null) {
                    return "休憩を終了してから退勤してください。";
                }
                attendance.setCheckOutTime(now);
            }
        }

        attendanceRepository.save(attendance);
        return null;
    }
}
