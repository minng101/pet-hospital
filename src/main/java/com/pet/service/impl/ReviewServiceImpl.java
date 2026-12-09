package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.Review;
import com.pet.mapper.ReviewMapper;
import com.pet.service.ReviewService;
import org.springframework.stereotype.Service;

/**
 * 服务评价业务实现。
 */
@Service
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {
}
