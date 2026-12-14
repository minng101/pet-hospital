package com.pet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.entity.Doctor;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 医生数据访问层。
 */
public interface DoctorMapper extends BaseMapper<Doctor> {
    @Select("SELECT * FROM doctor WHERE id = #{id} FOR SHARE")
    Doctor selectByIdForShare(@Param("id") Long id);
}
