package com.example.iotplatform.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.iotplatform.device.entity.Device;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface DeviceMapper extends BaseMapper<Device> {

    @Select("SELECT COUNT(*) FROM device WHERE product_id = #{productId}")
    long countByProductId(@Param("productId") String productId);
}
