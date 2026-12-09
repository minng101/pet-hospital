package com.pet.controller;

import com.pet.entity.*;
import com.pet.mapper.DoctorMapper;
import com.pet.mapper.PetMapper;
import com.pet.mapper.SysUserMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 页面装配助手：把外键 ID 翻译成页面要显示的名称，
 * 避免每个控制器重复写同样的查询，也避免在实体里堆 SQL。
 */
@Component
public class ViewHelper {

    private final PetMapper petMapper;
    private final DoctorMapper doctorMapper;
    private final SysUserMapper userMapper;

    public ViewHelper(PetMapper petMapper, DoctorMapper doctorMapper, SysUserMapper userMapper) {
        this.petMapper = petMapper;
        this.doctorMapper = doctorMapper;
        this.userMapper = userMapper;
    }

    public void fillPets(List<Pet> pets) {
        Map<Long, String> names = userMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u.getRealName() == null ? u.getUsername() : u.getRealName(), (a, b) -> a));
        pets.forEach(p -> p.setOwnerName(names.getOrDefault(p.getUserId(), "—")));
    }

    public void fillAppointments(List<Appointment> list) {
        Map<Long, String> petNames = petMapper.selectList(null).stream()
                .collect(Collectors.toMap(Pet::getId, Pet::getName, (a, b) -> a));
        Map<Long, Doctor> doctors = doctorMapper.selectList(null).stream()
                .collect(Collectors.toMap(Doctor::getId, Function.identity(), (a, b) -> a));
        Map<Long, String> users = userMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u.getRealName() == null ? u.getUsername() : u.getRealName(), (a, b) -> a));
        for (Appointment a : list) {
            a.setPetName(petNames.getOrDefault(a.getPetId(), "—"));
            Doctor d = doctors.get(a.getDoctorId());
            a.setDoctorName(d == null ? "—" : d.getName());
            a.setDepartment(d == null ? "—" : d.getDepartment());
            a.setUserName(users.getOrDefault(a.getUserId(), "—"));
        }
    }

    public void fillAppointment(Appointment a) {
        fillAppointments(List.of(a));
    }

    public void fillRecords(List<MedicalRecord> list) {
        Map<Long, String> petNames = petMapper.selectList(null).stream()
                .collect(Collectors.toMap(Pet::getId, Pet::getName, (a, b) -> a));
        Map<Long, String> doctorNames = doctorMapper.selectList(null).stream()
                .collect(Collectors.toMap(Doctor::getId, Doctor::getName, (a, b) -> a));
        list.forEach(r -> {
            r.setPetName(petNames.getOrDefault(r.getPetId(), "—"));
            r.setDoctorName(doctorNames.getOrDefault(r.getDoctorId(), "—"));
        });
    }

    public void fillHospitalizations(List<Hospitalization> list) {
        Map<Long, String> petNames = petMapper.selectList(null).stream()
                .collect(Collectors.toMap(Pet::getId, Pet::getName, (a, b) -> a));
        Map<Long, String> doctorNames = doctorMapper.selectList(null).stream()
                .collect(Collectors.toMap(Doctor::getId, Doctor::getName, (a, b) -> a));
        for (Hospitalization h : list) {
            h.setPetName(petNames.getOrDefault(h.getPetId(), "—"));
            h.setDoctorName(doctorNames.getOrDefault(h.getDoctorId(), "—"));
            LocalDate end = h.getOutDate() == null ? LocalDate.now() : h.getOutDate();
            long days = ChronoUnit.DAYS.between(h.getInDate(), end);
            h.setDays((int) Math.max(days, 1));
        }
    }

    public void fillVaccinations(List<Vaccination> list) {
        Map<Long, String> petNames = petMapper.selectList(null).stream()
                .collect(Collectors.toMap(Pet::getId, Pet::getName, (a, b) -> a));
        list.forEach(v -> v.setPetName(petNames.getOrDefault(v.getPetId(), "—")));
    }
}
