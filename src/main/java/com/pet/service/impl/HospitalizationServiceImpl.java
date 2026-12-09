package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.Hospitalization;
import com.pet.mapper.HospitalizationMapper;
import com.pet.service.HospitalizationService;
import org.springframework.stereotype.Service;

/**
 * 住院登记业务实现。
 */
@Service
public class HospitalizationServiceImpl extends ServiceImpl<HospitalizationMapper, Hospitalization> implements HospitalizationService {
}
