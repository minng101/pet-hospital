package com.pet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.entity.Medicine;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 药品数据访问层。
 */
public interface MedicineMapper extends BaseMapper<Medicine> {
    @Select("SELECT * FROM medicine WHERE id = #{id} FOR UPDATE")
    Medicine selectByIdForUpdate(@Param("id") Long id);
}
