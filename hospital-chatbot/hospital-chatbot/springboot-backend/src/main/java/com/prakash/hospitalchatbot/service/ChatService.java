package com.prakash.hospitalchatbot.service;

import com.prakash.hospitalchatbot.model.Doctor;
import com.prakash.hospitalchatbot.model.DoctorSchedule;
import com.prakash.hospitalchatbot.repository.DoctorRepository;
import com.prakash.hospitalchatbot.repository.DoctorScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final PythonAIService pythonAIService;

    public Map<String, Object> processSymptoms(String symptoms) {
        Map<String, Object> result = new HashMap<>();

        // Step 1: ask Python (Llama3.2) whether this is a greeting/small talk or an actual symptom
        Map<String, String> aiResponse = pythonAIService.suggestDoctor(symptoms);

        if ("general".equals(aiResponse.get("type"))) {
            result.put("message", aiResponse.get("message"));
            return result;
        }

        String specialization = aiResponse.get("specialization");
        String reason = aiResponse.get("reason");

        // Step 2: get doctors of that specialization
        List<Doctor> doctors = doctorRepository.findBySpecializationIgnoreCase(specialization);
        if (doctors.isEmpty()) {
            result.put("message", "No doctors found for " + specialization);
            return result;
        }

        // Step 3: today's day
        String today = LocalDate.now()
                .getDayOfWeek()
                .getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                .toUpperCase();

        // Step 4: build doctor list with availability
        List<Map<String, Object>> doctorList = new ArrayList<>();
        for (Doctor doctor : doctors) {
            Map<String, Object> docInfo = new HashMap<>();
            docInfo.put("name", doctor.getName());
            docInfo.put("specialization", doctor.getSpecialization());
            docInfo.put("phone", doctor.getPhone());

            List<DoctorSchedule> allSchedules = scheduleRepository.findByDoctorId(doctor.getId());
            List<Map<String, String>> scheduleList = new ArrayList<>();
            for (DoctorSchedule s : allSchedules) {
                scheduleList.add(Map.of(
                        "day", s.getDayOfWeek(),
                        "start", s.getStartTime().toString(),
                        "end", s.getEndTime().toString()
                ));
            }
            docInfo.put("allSchedules", scheduleList);

            List<DoctorSchedule> todaySchedule = scheduleRepository
                    .findByDoctorIdAndDayOfWeek(doctor.getId(), today);

            if (!todaySchedule.isEmpty()) {
                DoctorSchedule ts = todaySchedule.get(0);
                docInfo.put("availableToday", true);
                docInfo.put("todayTiming", ts.getStartTime() + " - " + ts.getEndTime());
            } else {
                docInfo.put("availableToday", false);
                docInfo.put("todayTiming", "Not available today");
            }

            doctorList.add(docInfo);
        }

        result.put("specialization", specialization);
        result.put("reason", reason);
        result.put("today", today);
        result.put("doctors", doctorList);

        return result;
    }
}
