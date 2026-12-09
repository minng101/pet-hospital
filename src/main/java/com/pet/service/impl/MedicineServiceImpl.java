package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.Medicine;
import com.pet.mapper.MedicineMapper;
import com.pet.service.MedicineService;
import org.springframework.stereotype.Service;

/**
 * 药品业务实现。
 */
@Service
public class MedicineServiceImpl extends ServiceImpl<MedicineMapper, Medicine> implements MedicineService {
}
