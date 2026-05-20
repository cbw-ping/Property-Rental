package com.bitejiuyeke.biteadminservice.map.domain.dto;

import lombok.Data;

/**
 * 城市搜索地点查询条件
 */
@Data
public class SuggestSearchDTO {

    /**
     * 搜索的关键字
     */
    private String keyword;

    /**
     * 腾讯地图搜索的城市范围
     */
    private String region;

    /**
     * 页码
     */
    private Integer pageIndex;

    /**
     * 每页的数量
     */
    private Integer pageSize;
}
