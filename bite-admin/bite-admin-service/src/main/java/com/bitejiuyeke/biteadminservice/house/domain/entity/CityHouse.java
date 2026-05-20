package com.bitejiuyeke.biteadminservice.house.domain.entity;

import com.bitejiuyeke.bitecommoncore.domain.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper=true)
public class CityHouse extends BaseDO {
    private Long cityId;
    private String cityName;
    private Long houseId;
}