package com.bitejiuyeke.biteadminservice.house.domain.dto;

import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.util.List;

/**
 * 完整的房源信息
 */
@Data
public class HouseDTO {
    private Long houseId;
    private Long userId;
    private String nickName;
    private String avatar;
    private String title;
    private String rentType;
    private Integer floor;
    private Integer allFloor;
    private String houseType;
    private String rooms;
    private String position;
    private Double area;
    private Double price;
    private String intro;
    //设备列表
    private List<DeviceDTO> devices;
    //标签列表
    private List<TagDTO> tags;
    private String headImage;
    private List<String> images;
    private Long cityId;
    private String cityName;
    private Long regionId;
    private String regionName;
    private String communityName;
    private String detailAddress;
    private Double longitude;
    private Double latitude;
    private String status;
    private String rentTimeCode;

//    public HouseDetailVO convertToVO() {
//        HouseDetailVO houseDetailVO = new HouseDetailVO();
//        BeanUtils.copyProperties(this, houseDetailVO);
//        return houseDetailVO;
//    }

    /**
     * 计算两地经纬度
     * @param longitude
     * @param latitude
     * @return
     */
    public double calculateDistance(Double longitude, Double latitude) {
        return Math.sqrt(Math.pow(this.longitude - longitude, 2) +
                Math.pow(this.latitude - latitude, 2));
    }
}
