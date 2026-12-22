package com.pet.service;

import com.pet.entity.Appointment;
import com.pet.entity.Hospitalization;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ClinicMessages {
    private final JdbcTemplate db;
    private static final String SEND = "INSERT INTO clinic_message(recipient,body,link) ";

    public ClinicMessages(JdbcTemplate db) {
        this.db = db;
    }

    public void send(Long user, String text, String link) {
        db.update(SEND + "VALUES(?,?,?)", user, text, link);
    }

    public void role(String role, String text, String link) {
        db.update(SEND + "SELECT id,?,? FROM sys_user WHERE role=? AND status=1", text, link, role);
    }

    public void doctor(Long id, String text, String link) {
        db.update(SEND + "SELECT user_id,?,? FROM doctor WHERE id=? AND user_id IS NOT NULL", text, link, id);
    }

    public void appointment(Appointment ap, String event) {
        String text = event + " · " + ap.getVisitDate() +
                ("AM".equals(ap.getPeriod()) ? " 上午" : " 下午") + " · #" + ap.getId();
        doctor(ap.getDoctorId(), text, "/doctor/workbench");
        role("ADMIN", text, "/admin/appointments");
    }

    public void hospital(Hospitalization h, String event) {
        String text = event + " · 住院单 #" + h.getId();
        db.update(SEND + "SELECT user_id,?,? FROM pet WHERE id=?", text, "/user/pets", h.getPetId());
        doctor(h.getDoctorId(), text, "/doctor/workbench");
    }

    public void announcement(String text) {
        db.update(SEND + "SELECT id,?,'/' FROM sys_user WHERE status=1 AND role IN ('USER','DOCTOR')", text);
    }
}
