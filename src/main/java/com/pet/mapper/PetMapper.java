package com.pet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.entity.Pet;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 宠物档案数据访问层。
 */
public interface PetMapper extends BaseMapper<Pet> {
    @Select("SELECT * FROM pet WHERE id = #{id} FOR UPDATE")
    Pet selectByIdForUpdate(@Param("id") Long id);
}
