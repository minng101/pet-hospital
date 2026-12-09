package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.Vaccination;
import com.pet.mapper.VaccinationMapper;
import com.pet.service.VaccinationService;
import org.springframework.stereotype.Service;

/**
 * 疫苗接种业务实现。
 */
@Service
public class VaccinationServiceImpl extends ServiceImpl<VaccinationMapper, Vaccination> implements VaccinationService {
}
