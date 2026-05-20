package com.bitejiuyeke.biteadminservice.house.domain.entity;

import com.bitejiuyeke.bitecommoncore.domain.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper=true)
public class HouseStatus extends BaseDO {
    private Long houseId;
    private String status;
    private String rentTimeCode;
    private Long rentStartTime;
    private Long rentEndTime;
}