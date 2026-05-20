package com.bitejiuyeke.biteadminservice.house.service.impl;
import java.math.BigDecimal;

import com.alibaba.nacos.client.naming.utils.CollectionUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bitejiuyeke.biteadminapi.config.domain.dto.DictionaryDataDTO;
import com.bitejiuyeke.biteadminservice.config.service.ISysDictionaryService;
import com.bitejiuyeke.biteadminservice.house.domain.dto.DeviceDTO;
import com.bitejiuyeke.biteadminservice.house.domain.dto.HouseAddOrEditReqDTO;
import com.bitejiuyeke.biteadminservice.house.domain.dto.HouseDTO;
import com.bitejiuyeke.biteadminservice.house.domain.dto.TagDTO;
import com.bitejiuyeke.biteadminservice.house.domain.entity.*;
import com.bitejiuyeke.biteadminservice.house.enums.HouseStatusEnum;
import com.bitejiuyeke.biteadminservice.house.mapper.*;
import com.bitejiuyeke.biteadminservice.house.service.IHouseService;
import com.bitejiuyeke.biteadminservice.map.domain.entity.SysRegion;
import com.bitejiuyeke.biteadminservice.map.mapper.RegionMapper;
import com.bitejiuyeke.biteadminservice.user.domain.entity.AppUser;
import com.bitejiuyeke.biteadminservice.user.mapper.AppUserMapper;
import com.bitejiuyeke.bitecommoncore.utils.BeanCopyUtil;
import com.bitejiuyeke.bitecommoncore.utils.JsonUtil;
import com.bitejiuyeke.bitecommondomain.domain.ResultCode;
import com.bitejiuyeke.bitecommondomain.exception.ServiceException;
import com.bitejiuyeke.bitecommonredis.service.RedisService;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Dictionary;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
public class HouseServiceImpl implements IHouseService {

    //城市房源映射key
    private static final String CITY_HOUSE_PREFIX = "house:list";
    //城市完整信息key
    private  static final String HOUSE_PREFIX = "house:";

    @Autowired
    private RegionMapper regionMapper;
    @Autowired
    private TagMapper tagMapper;
    @Autowired
    private HouseMapper houseMapper;
    @Autowired
    private TagHouseMapper tagHouseMapper;
    @Autowired
    private HouseStatusMapper houseStatusMapper;
    @Autowired
    private CityHouseMapper cityHouseMapper;
    @Autowired
    private RedisService redisService;
    @Autowired
    private AppUserMapper appUserMapper;
    @Autowired
    private ISysDictionaryService sysDictionaryService;
    /**
     * 新增或修改房源基本信息
     * @param houseAddOrEditReqDTO
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addOrEdit(HouseAddOrEditReqDTO houseAddOrEditReqDTO) {
        //1.检验参数
        checkAddOrEditReq(houseAddOrEditReqDTO);
        //2.设置房源基本信息
        House house = new House();
        house.setUserId(houseAddOrEditReqDTO.getUserId());
        house.setTitle(houseAddOrEditReqDTO.getTitle());
        house.setRentType(houseAddOrEditReqDTO.getRentType());
        house.setFloor(houseAddOrEditReqDTO.getFloor());
        house.setAllFloor(houseAddOrEditReqDTO.getAllFloor());
        house.setHouseType(houseAddOrEditReqDTO.getHouseType());
        house.setRooms(houseAddOrEditReqDTO.getRooms());
        house.setPosition(houseAddOrEditReqDTO.getPosition());
        house.setArea(BigDecimal.valueOf(houseAddOrEditReqDTO.getArea()));
        house.setPrice(BigDecimal.valueOf(houseAddOrEditReqDTO.getPrice()));
        house.setIntro(houseAddOrEditReqDTO.getIntro());
        house.setDevices(
                houseAddOrEditReqDTO.getDevices().stream()
                        .filter(s-> !s.isEmpty())
                        .collect(Collectors.joining(","))
        );
        house.setHeadImage(houseAddOrEditReqDTO.getHeadImage());
        house.setImages(JsonUtil.obj2String(houseAddOrEditReqDTO.getImages()));
        house.setCityId(houseAddOrEditReqDTO.getCityId());
        house.setCityName(houseAddOrEditReqDTO.getCityName());
        house.setRegionId(houseAddOrEditReqDTO.getRegionId());
        house.setRegionName(houseAddOrEditReqDTO.getRegionName());
        house.setCommunityName(houseAddOrEditReqDTO.getCommunityName());
        house.setDetailAddress(houseAddOrEditReqDTO.getDetailAddress());
        house.setLongitude(BigDecimal.valueOf(houseAddOrEditReqDTO.getLongitude()));
        house.setLatitude(BigDecimal.valueOf(houseAddOrEditReqDTO.getLatitude()));
        //如果是新增，调用完之后，house里会填充
        houseMapper.insertOrUpdate(house);


        //4.编辑 需要判断是否更新，城市房源映射，标签房源映射
        //4.1新增Mysql
        //4.2新增Redis
        //判断是否需要修改城市房源的映射
        if(null != houseAddOrEditReqDTO.getHouseId()){
            House existHouse = houseMapper.selectById(houseAddOrEditReqDTO.getHouseId());
            if(cityHouseNeedChange(existHouse,houseAddOrEditReqDTO.getCityId())){
                //改变才更新
                editCityHouses();
            }
            //判断是否需要修改标签房源的映射
            List<TagHouse> tagHouses = tagHouseMapper.selectList(
                    new LambdaQueryWrapper<TagHouse>()
                            .eq(TagHouse::getHouseId,houseAddOrEditReqDTO.getHouseId()));
            if(tagHouseNeedChange(tagHouses,houseAddOrEditReqDTO.getTagCodes())){
                //改变才更新
                editTagHouses();
            }
        }


        //3.新增
        //3.1新增Mysql(House HouseStatus TagHouse CityHouse)
        //3.2新增Redis
        if(null == houseAddOrEditReqDTO.getHouseId()){
            //新增HouseStatus TagHouse CityHouse 都需要一个houseId 去做关联
            HouseStatus houseStatus = new HouseStatus();
            houseStatus.setHouseId(house.getId());
            houseStatus.setStatus(HouseStatusEnum.UP.name());
            houseStatusMapper.insert(houseStatus);

            addCityHouse(house.getId(),house.getCityId(),house.getCityName());

            addTagHouses(house.getId(),houseAddOrEditReqDTO.getTagCodes() );
        }



        //5.缓存房源完整信息
        cacheHouse(house.getId());
        return house.getId();
    }

    /**
     * 编辑城市房源映射（mysql,redis）
     * @param houseId
     * @param oldCityId
     * @param newCityId
     * @param newCityName
     */
    private void editCityHouses(Long houseId,Long oldCityId,Long newCityId,String newCityName) {
        //删掉老的映射记录
        cityHouseMapper.delete(new LambdaQueryWrapper<CityHouse>()
                .eq(CityHouse::getCityId,oldCityId)
                .eq(CityHouse::getHouseId,houseId));
        //新增新的映射记录
        CityHouse cityHouse = new CityHouse();
        cityHouse.setHouseId(houseId);
        cityHouse.setCityId(newCityId);
        cityHouse.setCityName(newCityName);
        cityHouseMapper.insert(cityHouse);
        //更新缓存
        cacheCityHouses(2,houseId,oldCityId,newCityId);
    }

    /**
     * 是否需要修改城市与房源映射的关系
     * @param oldHouse
     * @param newCityId
     * @return
     */
    private boolean cityHouseNeedChange(House oldHouse,  Long newCityId) {
        return !oldHouse.getCityId().equals(newCityId);
    }


    /**
     * 缓存房源完整信息
     * @param houseId
     */
    private void cacheHouse(Long houseId) {
        if(null == houseId){
            return;
        }
        //先查
        HouseDTO houseDTO = getHouseDTObyID(houseId);
        if(null == houseDTO){
            log.warn("缓存房源信息时，查询房源错误");
        }
        //缓存
        cacheHouse(houseDTO);
    }

    /**
     * 根据房源ID查询房源详细信息
     * @param houseId
     * @return
     */
    private HouseDTO getHouseDTObyID(Long houseId){
        if(null == houseId){
            return null;
        }
        //包括房源，状态，tagHouse关联信息，房东信息
        House house = houseMapper.selectById(houseId);
        if(null == house){
            log.error("查询房源失败，houseId:{}",houseId);
            return null;
        }
        AppUser appUser = appUserMapper.selectById(house.getUserId());
        if(null == appUser){
            log.error("查询的房源房东信息不存在，houseId:{},userId:{}",houseId,house.getUserId());
            return null;
        }
        HouseStatus houseStatus = houseStatusMapper.selectOne(
                new LambdaQueryWrapper<HouseStatus>().eq(HouseStatus::getHouseId,houseId)
        );
        if(null == houseStatus){
            log.error("查询的房源信息不存在，houseId:{}",houseId);
        }
        List<TagHouse> tagHouses = tagHouseMapper.selectList(
                new LambdaQueryWrapper<TagHouse>().eq(TagHouse::getHouseId,houseId));
        //组装完整的房源信息
        return convertToHouseDTO(house,appUser,houseStatus,tagHouses);

    }

    /**
     * 组装房源完整信息
     * @param house
     * @param appUser
     * @param houseStatus
     * @param tagHouses
     * @return
     */
    private HouseDTO convertToHouseDTO(House house, AppUser appUser, HouseStatus houseStatus, List<TagHouse> tagHouses) {
        if(null == house||houseStatus == null||appUser == null){
            log.warn("房源信息不完整");
            return null;
        }
        HouseDTO houseDTO = new HouseDTO();
        BeanUtils.copyProperties(house,houseDTO);
        BeanUtils.copyProperties(houseStatus,houseDTO);
        BeanUtils.copyProperties(appUser,houseDTO);


        houseDTO.setArea(house.getArea().doubleValue());
        houseDTO.setPrice(house.getPrice().doubleValue());
        houseDTO.setLongitude(house.getLongitude().doubleValue());
        houseDTO.setLatitude(house.getLatitude().doubleValue());

        houseDTO.setImages(JsonUtil.string2List(house.getImages(), String.class));

        List<String> dataKeys = Arrays.stream(house.getDevices().split(","))
                .distinct()
                .collect(Collectors.toList());

        List<DictionaryDataDTO> deviceDataDTOs = sysDictionaryService.getDicDataByKeys(dataKeys);
        List<DeviceDTO> deviceDTOS = deviceDataDTOs.stream()
                        .map(dataDTO->{
                            DeviceDTO deviceDTO = new DeviceDTO();
                            deviceDTO.setDeviceCode(dataDTO.getDataKey());
                            deviceDTO.setDeviceName(dataDTO.getValue());
                            return deviceDTO;
                        }).collect(Collectors.toList());
        houseDTO.setDevices(deviceDTOS);
        List<String> tagCodes = tagHouses.stream()
                        .map(TagHouse::getTagCode)
                                .distinct()
                                        .collect(Collectors.toUnmodifiableList());
        if(!CollectionUtils.isEmpty(tagCodes)){
            List<Tag> tags = tagMapper.selectList(new LambdaQueryWrapper<Tag>().in(Tag::getTagCode, tagCodes));
            houseDTO.setTags(BeanCopyUtil.copyListProperties(tags, TagDTO::new));
        }

    }

    /**
     * 缓存房源完整数据houseDTO
     * @param houseDTO
     */
    private void cacheHouse(HouseDTO houseDTO) {
        if(null == houseDTO){
            log.warn("要缓存的房源详细信息为空");
            return;
        }
        //缓存
        try{
            redisService.setCacheObject(HOUSE_PREFIX + houseDTO.getHouseId(), JsonUtil.obj2String(houseDTO));
        }catch (Exception e){
            log.error("缓存房源完整信息时发生异常，houseId:{}",JsonUtil.obj2String(houseDTO),e);
        }

    }

    /**
     * 新增标签房源映射关系
     */
    private void addTagHouses(Long houseId, List<String> tagCodes) {
        List<TagHouse> tagHouses = tagCodes.stream()
                .map(tagcode->{
                    TagHouse tagHouse = new TagHouse();
                    tagHouse.setTagCode(tagcode);
                    tagHouse.setHouseId(houseId);
                    return tagHouse;
                }).collect(Collectors.toList());
        tagHouseMapper.insert(tagHouses);
    }


    /**
     * 新增城市房源映射信息（mysql,redis）
     */
    private void addCityHouse(Long houseId,Long cityId,String cityName) {
        CityHouse cityHouse = new CityHouse();
        cityHouse.setCityId(cityId);
        cityHouse.setCityName(cityName);
        cityHouse.setHouseId(houseId);
        cityHouseMapper.insert(cityHouse);

        //新增城市列表缓存
        cacheCityHouses(1,houseId,null,cityId);
    }

    /**
     * 缓存城市房源映射关系
     * @param op
     * @param houseId
     * @param oldCityId
     * @param newCityId
     */
    private void cacheCityHouses(int op,Long houseId,Long oldCityId,Long newCityId) {
        try{
            if (1 == op) {
                //新增城市下的房源ID
                redisService.setCacheList(CITY_HOUSE_PREFIX + newCityId,Arrays.asList(houseId));
            } else if (2 == op) {
                //修改场景
                //删除老城市下的房源
                redisService.removeForList(CITY_HOUSE_PREFIX+oldCityId,houseId);
                //新增新城市下的房源
                redisService.setCacheList(CITY_HOUSE_PREFIX+newCityId,Arrays.asList(houseId));
            }else{
                log.error("无效的操作：缓存城市房源关联信息");
            }
        }catch (Exception e){
            log.error("缓存城市下的房源列表发生异常，op:{},houseId:{},oldCityId:{},newCityId:{}",op,houseId,oldCityId,newCityId);
            throw e;
        }

    }

    /**
     * 校验新增或编辑房源请求参数
     * @param houseAddOrEditReqDTO
     */
    private void checkAddOrEditReq(HouseAddOrEditReqDTO houseAddOrEditReqDTO) {

        //1.校验房东信息
        AppUser appUser = appUserMapper.selectById(houseAddOrEditReqDTO.getUserId());
        if (appUser == null) {
            throw new ServiceException("房东id不存在：",ResultCode.INVALID_CODE.getCode());
        }
        //2.校验地址信息(城市id，区域id)
        List<Long> regionIds = Arrays.asList(
                houseAddOrEditReqDTO.getRegionId(),
                houseAddOrEditReqDTO.getCityId()
        );
        List<SysRegion> regions = regionMapper.selectBatchIds(regionIds);
        if(regionIds.size() != regions.size()){
            throw new ServiceException("传递的城市信息有误：",ResultCode.INVALID_CODE.getCode());
        }

        //3。校验标签码
        LambdaQueryWrapper<Tag> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(Tag::getTagCode, houseAddOrEditReqDTO.getTagCodes());
        List<Tag> tags = tagMapper.selectList(queryWrapper);
        houseAddOrEditReqDTO.setTagCodes(
                houseAddOrEditReqDTO.getTagCodes()
                        .stream()
                        .distinct()
                        .collect(Collectors.toUnmodifiableList())
        );
        if(houseAddOrEditReqDTO.getTagCodes().size() != tags.size()){
            throw new ServiceException("传递的标签列表有误",ResultCode.INVALID_PARA.getCode());
        }
        //4.设备码
    }


}
