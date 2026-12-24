package com.dongd.oms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.oms.FreightCalcResult;
import com.dongd.common.pojo.dto.oms.FreightDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.oms.pojo.dto.FreightCalcItem;
import com.dongd.oms.pojo.entity.Freight;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 运费模版 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IFreightService extends IService<Freight> {

    /**
     * 获取运费模板（本地缓存，运费模板变动极少，避免下单链路重复查询数据库）
     */
    Freight getCachedById(Long id);

    /**
     * 清除指定模板缓存
     */
    void evictCache(Long id);

    /**
     * 清除全部模板缓存
     */
    void evictAllCache();

    /**
     * 查询模板详情（含地区规则）
     */
    FreightDto getDetailById(Long id);

    /**
     * 批量查询模板（不含地区规则）
     */
    List<FreightDto> listDtoByIds(List<Long> ids);

    /**
     * 新增运费模板
     */
    Result<Void> saveFreight(FreightDto dto);

    /**
     * 修改运费模板
     */
    Result<Void> updateFreight(FreightDto dto);

    /**
     * 删除运费模板（被商品引用时禁止删除）
     */
    Result<Void> removeFreight(Long id);

    /**
     * 启用/停用运费模板
     */
    Result<Void> updateStatus(Long id, Byte status);

    /**
     * 分页查询运费模板
     */
    PageResult<FreightDto> pageFreight(long current, long size, String keyword);

    /**
     * 计算运费
     * <p>
     * 同一运费模板的商品合并重量/件数后只计算一次首重；
     * 支持按重量或按件计费、地区加价/不可配送、满额/满件免邮。
     * </p>
     *
     * @param items       商品项
     * @param province    收货省份
     * @param city        收货城市
     * @param goodsAmount 商品总金额（用于满额包邮判断）
     * @return 运费计算结果
     * @throws FreightException 模板缺失/停用、配置非法或地区不可配送时抛出
     */
    FreightCalcResult calculate(List<FreightCalcItem> items, String province, String city, BigDecimal goodsAmount);
}
