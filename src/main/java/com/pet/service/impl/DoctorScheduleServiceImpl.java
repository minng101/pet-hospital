package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.DoctorSchedule;
import com.pet.mapper.DoctorScheduleMapper;
import com.pet.service.DoctorScheduleService;
import org.springframework.stereotype.Service;

/**
 * 医生排班业务实现。
 */
@Service
public class DoctorScheduleServiceImpl extends ServiceImpl<DoctorScheduleMapper, DoctorSchedule> implements DoctorScheduleService {
}
