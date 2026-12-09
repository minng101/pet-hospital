package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.Prescription;
import com.pet.mapper.PrescriptionMapper;
import com.pet.service.PrescriptionService;
import org.springframework.stereotype.Service;

/**
 * 处方明细业务实现。
 */
@Service
public class PrescriptionServiceImpl extends ServiceImpl<PrescriptionMapper, Prescription> implements PrescriptionService {
}
