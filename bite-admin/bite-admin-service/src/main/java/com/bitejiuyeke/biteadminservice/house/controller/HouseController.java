package com.bitejiuyeke.biteadminservice.house.controller;

import com.bitejiuyeke.biteadminservice.house.domain.dto.HouseAddOrEditReqDTO;
import com.bitejiuyeke.biteadminservice.house.service.IHouseService;
import com.bitejiuyeke.bitecommondomain.domain.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 房源管理
 */
@RestController
@RequestMapping("/house")
public class HouseController {


    @Autowired
    private IHouseService houseService;
    /**
     * 新增或编辑房源
     * @param houseAddOrEditReqDTO
     * @return
     */
    @PostMapping("/add_edit")
    public R<Long> addOrEdit(@Validated @RequestBody HouseAddOrEditReqDTO houseAddOrEditReqDTO) {
        return R.ok(houseService.addOrEdit(houseAddOrEditReqDTO));
    }
}
