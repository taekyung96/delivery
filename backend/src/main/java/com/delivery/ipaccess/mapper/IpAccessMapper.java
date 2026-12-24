package com.delivery.ipaccess.mapper;

import com.delivery.ipaccess.vo.IpAccessRowVo;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface IpAccessMapper {

    List<IpAccessRowVo> findAll();
}
