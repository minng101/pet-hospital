package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.MedicalRecord;
import com.pet.mapper.MedicalRecordMapper;
import com.pet.service.MedicalRecordService;
import org.springframework.stereotype.Service;

/**
 * 电子病历业务实现。
 */
@Service
public class MedicalRecordServiceImpl extends ServiceImpl<MedicalRecordMapper, MedicalRecord> implements MedicalRecordService {
}
