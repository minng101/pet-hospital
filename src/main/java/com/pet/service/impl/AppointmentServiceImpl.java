package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.Appointment;
import com.pet.mapper.AppointmentMapper;
import com.pet.service.AppointmentService;
import org.springframework.stereotype.Service;

/**
 * 预约挂号业务实现。
 */
@Service
public class AppointmentServiceImpl extends ServiceImpl<AppointmentMapper, Appointment> implements AppointmentService {
}
