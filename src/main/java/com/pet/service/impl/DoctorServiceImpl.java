package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.Doctor;
import com.pet.mapper.DoctorMapper;
import com.pet.service.DoctorService;
import org.springframework.stereotype.Service;

/**
 * 医生业务实现。
 */
@Service
public class DoctorServiceImpl extends ServiceImpl<DoctorMapper, Doctor> implements DoctorService {
}
