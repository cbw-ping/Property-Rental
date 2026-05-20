package com.bitejiuyeke.biteadminservice.house.service;

import com.bitejiuyeke.biteadminservice.house.domain.dto.HouseAddOrEditReqDTO;

public interface IHouseService {
    /**
     * 新增或修改房源基本信息
     * @param houseAddOrEditReqDTO
     * @return
     */
    Long addOrEdit(HouseAddOrEditReqDTO houseAddOrEditReqDTO);
}
