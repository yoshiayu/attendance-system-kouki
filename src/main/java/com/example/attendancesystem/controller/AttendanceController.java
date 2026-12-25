package com.example.attendancesystem.controller;

import com.example.attendancesystem.entity.User;
import com.example.attendancesystem.service.AttendanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AttendanceController {
    private final AttendanceService attendanceService;

    @Autowired
    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    // GET: 社員選択画面を表示する
    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("users", attendanceService.getUsers());
        return "index";
    }

    // GET: 選択した社員の打刻画面と履歴を表示する
    @GetMapping("/attendance")
    public String showAttendance(@RequestParam("userId") Long userId, Model model,
                                 RedirectAttributes redirectAttributes) {
        User user = attendanceService.getUser(userId);
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "社員が見つかりません。");
            return "redirect:/";
        }
        model.addAttribute("user", user);
        model.addAttribute("todayAttendance", attendanceService.getTodayAttendance(user));
        model.addAttribute("attendanceRecords", attendanceService.getUserAttendance(user));
        return "employee_dashboard";
    }

    // POST: ボタンから受け取った打刻種別に応じて登録・更新する
    @PostMapping("/attendance/punch")
    public String punch(@RequestParam("userId") Long userId,
                        @RequestParam("type") String type,
                        RedirectAttributes redirectAttributes) {
        User user = attendanceService.getUser(userId);
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "社員が見つかりません。");
            return "redirect:/";
        }
        String error = attendanceService.punch(user, type);
        if (error == null) {
            redirectAttributes.addFlashAttribute("message", "打刻しました。");
        } else {
            redirectAttributes.addFlashAttribute("error", error);
        }
        // POSTの後はGETに戻す。画面の再読み込みによる二重送信を防ぐ。
        redirectAttributes.addAttribute("userId", userId);
        return "redirect:/attendance";
    }

    // GET: 全社員の勤怠一覧を表示する（管理者権限は追加課題）
    @GetMapping("/attendance/list")
    public String list(Model model) {
        model.addAttribute("allAttendanceRecords", attendanceService.getAllAttendance());
        return "admin_dashboard";
    }
}
