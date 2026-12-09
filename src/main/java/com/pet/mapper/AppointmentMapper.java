package com.pet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.entity.Appointment;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 预约挂号数据访问层。
 */
public interface AppointmentMapper extends BaseMapper<Appointment> {
    @Update("UPDATE appointment SET status = #{nextStatus} WHERE id = #{id} AND status = #{expectedStatus}")
    int transitionStatus(@Param("id") Long id, @Param("expectedStatus") String expectedStatus,
                         @Param("nextStatus") String nextStatus);
}
