package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.Notice;
import com.pet.mapper.NoticeMapper;
import com.pet.service.NoticeService;
import org.springframework.stereotype.Service;

/**
 * 公告业务实现。
 */
@Service
public class NoticeServiceImpl extends ServiceImpl<NoticeMapper, Notice> implements NoticeService {
}
