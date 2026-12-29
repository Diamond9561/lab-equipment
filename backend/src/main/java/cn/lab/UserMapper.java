package cn.lab;

import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

@Mapper
interface UserMapper extends BaseMapper<AppUser> {}
