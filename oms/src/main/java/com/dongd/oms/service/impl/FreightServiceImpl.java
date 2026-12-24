package com.dongd.oms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.oms.FreightCalcResult;
import com.dongd.common.pojo.dto.oms.FreightDto;
import com.dongd.common.pojo.dto.oms.FreightRegionDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.oms.feign.PmsFeignService;
import com.dongd.oms.mapper.FreightMapper;
import com.dongd.oms.mapper.FreightRegionMapper;
import com.dongd.oms.pojo.dto.FreightCalcItem;
import com.dongd.oms.pojo.entity.Freight;
import com.dongd.oms.pojo.entity.FreightRegion;
import com.dongd.oms.service.FreightException;
import com.dongd.oms.service.IFreightService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * <p>
 * 运费模版 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FreightServiceImpl extends ServiceImpl<FreightMapper, Freight> implements IFreightService {

    private static final int MAX_CACHE_SIZE = 256;
    private static final long CACHE_TTL_MILLIS = 5 * 60 * 1000L;

    private final FreightRegionMapper freightRegionMapper;
    private final PmsFeignService pmsFeignService;

    private final Map<Long, CacheEntry> freightCache = new ConcurrentHashMap<>();
    private final Map<Long, RegionCacheEntry> regionCache = new ConcurrentHashMap<>();

    private record CacheEntry(Freight freight, long expireAt) {
    }

    private record RegionCacheEntry(List<FreightRegion> regions, long expireAt) {
    }

    @Override
    public Freight getCachedById(Long id) {
        if (id == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        CacheEntry entry = freightCache.get(id);
        if (entry != null && entry.expireAt() > now) {
            return entry.freight();
        }
        if (entry != null) {
            freightCache.remove(id);
        }
        Freight freight = getById(id);
        if (freight != null) {
            if (freightCache.size() >= MAX_CACHE_SIZE) {
                evictExpired(now);
                if (freightCache.size() >= MAX_CACHE_SIZE) {
                    freightCache.clear();
                }
            }
            freightCache.put(id, new CacheEntry(freight, now + CACHE_TTL_MILLIS));
        }
        return freight;
    }

    private void evictExpired(long now) {
        freightCache.entrySet().removeIf(e -> e.getValue().expireAt() <= now);
        regionCache.entrySet().removeIf(e -> e.getValue().expireAt() <= now);
    }

    @Override
    public void evictCache(Long id) {
        if (id != null) {
            freightCache.remove(id);
            regionCache.remove(id);
        }
    }

    @Override
    public void evictAllCache() {
        freightCache.clear();
        regionCache.clear();
    }

    @Override
    public FreightDto getDetailById(Long id) {
        Freight freight = getCachedById(id);
        if (freight == null) {
            return null;
        }
        FreightDto dto = BeanUtil.copyProperties(freight, FreightDto.class);
        dto.setRegions(BeanUtil.copyToList(getCachedRegions(List.of(id)), FreightRegionDto.class));
        return dto;
    }

    @Override
    public List<FreightDto> listDtoByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return BeanUtil.copyToList(listByIds(ids), FreightDto.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> saveFreight(FreightDto dto) {
        String error = validateDto(dto);
        if (error != null) {
            return Result.error(error);
        }
        Long count = lambdaQuery().eq(Freight::getName, dto.getName().trim()).count();
        if (count != null && count > 0) {
            return Result.error("运费模板名称已存在");
        }
        Freight freight = BeanUtil.copyProperties(dto, Freight.class);
        freight.setId(null);
        freight.setName(dto.getName().trim());
        applyDefaults(freight);
        save(freight);
        saveRegions(freight.getId(), dto.getRegions());
        if (freight.getIsDefault() != null && freight.getIsDefault() == 1) {
            clearOtherDefault(freight.getId());
        }
        evictCache(freight.getId());
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> updateFreight(FreightDto dto) {
        if (dto.getId() == null) {
            return Result.error("运费模板id不能为空");
        }
        if (getById(dto.getId()) == null) {
            return Result.error("运费模板不存在");
        }
        String error = validateDto(dto);
        if (error != null) {
            return Result.error(error);
        }
        Long count = lambdaQuery()
                .eq(Freight::getName, dto.getName().trim())
                .ne(Freight::getId, dto.getId())
                .count();
        if (count != null && count > 0) {
            return Result.error("运费模板名称已存在");
        }
        Freight freight = BeanUtil.copyProperties(dto, Freight.class);
        freight.setName(dto.getName().trim());
        applyDefaults(freight);
        updateById(freight);
        replaceRegions(freight.getId(), dto.getRegions());
        if (freight.getIsDefault() != null && freight.getIsDefault() == 1) {
            clearOtherDefault(freight.getId());
        }
        evictCache(freight.getId());
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> removeFreight(Long id) {
        if (id == null) {
            return Result.error("运费模板id不能为空");
        }
        if (getById(id) == null) {
            return Result.error("运费模板不存在");
        }
        try {
            Result<Long> refResult = pmsFeignService.countByFreightId(id);
            if (refResult != null && "200".equals(refResult.getCode()) && refResult.getData() != null
                    && refResult.getData() > 0) {
                return Result.error("该运费模板仍被 " + refResult.getData() + " 个商品引用，无法删除");
            }
        } catch (Exception e) {
            log.warn("校验运费模板商品引用失败，id={}: {}", id, e.getMessage());
            return Result.error("校验运费模板引用关系失败，请稍后重试");
        }
        freightRegionMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FreightRegion>()
                .eq(FreightRegion::getFreightId, id));
        removeById(id);
        evictCache(id);
        return Result.success();
    }

    @Override
    public Result<Void> updateStatus(Long id, Byte status) {
        if (id == null) {
            return Result.error("运费模板id不能为空");
        }
        if (status == null || (status != 0 && status != 1)) {
            return Result.error("状态只能为0或1");
        }
        if (getById(id) == null) {
            return Result.error("运费模板不存在");
        }
        lambdaUpdate().eq(Freight::getId, id).set(Freight::getStatus, status).update();
        evictCache(id);
        return Result.success();
    }

    @Override
    public PageResult<FreightDto> pageFreight(long current, long size, String keyword) {
        long pageNo = current < 1 ? 1 : current;
        long pageSize = size < 1 ? 10 : Math.min(size, 100);
        Page<Freight> page = lambdaQuery()
                .like(StrUtil.isNotBlank(keyword), Freight::getName, StrUtil.trim(keyword))
                .orderByDesc(Freight::getIsDefault)
                .orderByDesc(Freight::getId)
                .page(new Page<>(pageNo, pageSize));
        return new PageResult<>(page.getTotal(), BeanUtil.copyToList(page.getRecords(), FreightDto.class));
    }

    private String validateDto(FreightDto dto) {
        if (dto == null) {
            return "运费模板不能为空";
        }
        if (StrUtil.isBlank(dto.getName())) {
            return "模板名称不能为空";
        }
        if (dto.getName().trim().length() > 50) {
            return "模板名称不能超过50个字符";
        }
        byte chargeType = dto.getChargeType() == null ? 0 : dto.getChargeType();
        if (chargeType != 0 && chargeType != 1) {
            return "计费方式只能为0（按重量）或1（按件数）";
        }
        if (dto.getFirstWeight() == null || dto.getFirstWeight().compareTo(BigDecimal.ZERO) <= 0) {
            return chargeType == 0 ? "首重必须大于0" : "首件数量必须大于0";
        }
        if (dto.getContinueWeight() == null || dto.getContinueWeight().compareTo(BigDecimal.ZERO) <= 0) {
            return chargeType == 0 ? "续重必须大于0" : "续件数量必须大于0";
        }
        if (dto.getFirstFee() == null || dto.getFirstFee().compareTo(BigDecimal.ZERO) < 0) {
            return "首费不能为空且不能小于0";
        }
        if (dto.getContinueFee() == null || dto.getContinueFee().compareTo(BigDecimal.ZERO) < 0) {
            return "续费不能为空且不能小于0";
        }
        if (dto.getFreeThreshold() != null && dto.getFreeThreshold().compareTo(BigDecimal.ZERO) <= 0) {
            return "满额包邮门槛必须大于0";
        }
        if (dto.getFreeQuantity() != null && dto.getFreeQuantity() <= 0) {
            return "满件包邮数量必须大于0";
        }
        if (dto.getStatus() != null && dto.getStatus() != 0 && dto.getStatus() != 1) {
            return "状态只能为0或1";
        }
        if (dto.getIsDefault() != null && dto.getIsDefault() != 0 && dto.getIsDefault() != 1) {
            return "默认模板标记只能为0或1";
        }
        if (CollUtil.isNotEmpty(dto.getRegions())) {
            Set<String> keys = new HashSet<>();
            for (FreightRegionDto region : dto.getRegions()) {
                if (region == null || StrUtil.isBlank(region.getProvince())) {
                    return "地区规则的省份不能为空";
                }
                String key = region.getProvince().trim() + "|" + StrUtil.trimToEmpty(region.getCity());
                if (!keys.add(key)) {
                    return "地区规则重复: " + region.getProvince().trim()
                            + (StrUtil.isNotBlank(region.getCity()) ? region.getCity().trim() : "");
                }
                if (region.getFirstFeeAdd() != null && region.getFirstFeeAdd().compareTo(BigDecimal.ZERO) < 0) {
                    return "地区首费加价不能小于0";
                }
                if (region.getContinueFeeAdd() != null && region.getContinueFeeAdd().compareTo(BigDecimal.ZERO) < 0) {
                    return "地区续费加价不能小于0";
                }
                if (region.getDeliverable() != null && region.getDeliverable() != 0 && region.getDeliverable() != 1) {
                    return "地区配送状态只能为0或1";
                }
                if (region.getFreeThreshold() != null && region.getFreeThreshold().compareTo(BigDecimal.ZERO) <= 0) {
                    return "地区满额包邮门槛必须大于0";
                }
            }
        }
        return null;
    }

    private void applyDefaults(Freight freight) {
        if (freight.getChargeType() == null) {
            freight.setChargeType((byte) 0);
        }
        if (freight.getStatus() == null) {
            freight.setStatus((byte) 1);
        }
        if (freight.getIsDefault() == null) {
            freight.setIsDefault((byte) 0);
        }
    }

    private void clearOtherDefault(Long id) {
        lambdaUpdate()
                .ne(Freight::getId, id)
                .eq(Freight::getIsDefault, (byte) 1)
                .set(Freight::getIsDefault, (byte) 0)
                .update();
        // 清空其他模板缓存，避免默认标记读取旧值
        evictAllCache();
    }

    private List<FreightRegion> getCachedRegions(List<Long> freightIds) {
        if (CollUtil.isEmpty(freightIds)) {
            return Collections.emptyList();
        }
        long now = System.currentTimeMillis();
        List<FreightRegion> result = new ArrayList<>();
        List<Long> missing = new ArrayList<>();
        for (Long id : freightIds) {
            if (id == null) {
                continue;
            }
            RegionCacheEntry entry = regionCache.get(id);
            if (entry != null && entry.expireAt() > now) {
                result.addAll(entry.regions());
            } else {
                if (entry != null) {
                    regionCache.remove(id);
                }
                missing.add(id);
            }
        }
        if (!missing.isEmpty()) {
            List<FreightRegion> fetched = listRegions(missing);
            Map<Long, List<FreightRegion>> grouped = fetched.stream()
                    .collect(Collectors.groupingBy(FreightRegion::getFreightId));
            if (regionCache.size() >= MAX_CACHE_SIZE) {
                evictExpired(now);
                if (regionCache.size() >= MAX_CACHE_SIZE) {
                    regionCache.clear();
                }
            }
            for (Long id : missing) {
                List<FreightRegion> regions = grouped.getOrDefault(id, Collections.emptyList());
                regionCache.put(id, new RegionCacheEntry(regions, now + CACHE_TTL_MILLIS));
                result.addAll(regions);
            }
        }
        return result;
    }

    private List<FreightRegion> listRegions(List<Long> freightIds) {
        if (CollUtil.isEmpty(freightIds)) {
            return Collections.emptyList();
        }
        return freightRegionMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FreightRegion>()
                        .in(FreightRegion::getFreightId, freightIds));
    }

    private void saveRegions(Long freightId, List<FreightRegionDto> regions) {
        if (CollUtil.isEmpty(regions)) {
            return;
        }
        List<FreightRegion> entities = new ArrayList<>();
        for (FreightRegionDto dto : regions) {
            FreightRegion entity = BeanUtil.copyProperties(dto, FreightRegion.class);
            entity.setId(null);
            entity.setFreightId(freightId);
            entity.setProvince(dto.getProvince().trim());
            entity.setCity(StrUtil.trimToNull(dto.getCity()));
            if (entity.getFirstFeeAdd() == null) {
                entity.setFirstFeeAdd(BigDecimal.ZERO);
            }
            if (entity.getContinueFeeAdd() == null) {
                entity.setContinueFeeAdd(BigDecimal.ZERO);
            }
            if (entity.getDeliverable() == null) {
                entity.setDeliverable((byte) 1);
            }
            entities.add(entity);
        }
        for (FreightRegion entity : entities) {
            freightRegionMapper.insert(entity);
        }
    }

    private void replaceRegions(Long freightId, List<FreightRegionDto> regions) {
        freightRegionMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FreightRegion>()
                .eq(FreightRegion::getFreightId, freightId));
        saveRegions(freightId, regions);
    }

    @Override
    public FreightCalcResult calculate(List<FreightCalcItem> items, String province, String city, BigDecimal goodsAmount) {
        FreightCalcResult result = new FreightCalcResult();
        if (CollUtil.isEmpty(items)) {
            result.setTotalAmount(BigDecimal.ZERO);
            result.setFreeShipping(true);
            return result;
        }
        BigDecimal totalGoods = goodsAmount == null ? BigDecimal.ZERO : goodsAmount;

        // 按运费模板分组，同一模板合并计费
        Map<Long, List<FreightCalcItem>> grouped = new LinkedHashMap<>();
        for (FreightCalcItem item : items) {
            if (item == null || item.getQuantity() == null || item.getQuantity() <= 0) {
                continue;
            }
            if (item.getFreightId() == null) {
                continue;
            }
            grouped.computeIfAbsent(item.getFreightId(), k -> new ArrayList<>()).add(item);
        }

        if (grouped.isEmpty()) {
            result.setTotalAmount(BigDecimal.ZERO);
            result.setFreeShipping(true);
            return result;
        }

        List<FreightRegion> regionRules = getCachedRegions(new ArrayList<>(grouped.keySet()));
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal nextFreeGap = null;
        boolean allFree = true;

        for (Map.Entry<Long, List<FreightCalcItem>> entry : grouped.entrySet()) {
            Long freightId = entry.getKey();
            Freight freight = getCachedById(freightId);
            if (freight == null) {
                throw new FreightException("商品运费模板不存在，请联系客服");
            }
            if (freight.getStatus() != null && freight.getStatus() == 0) {
                throw new FreightException("商品运费模板“" + freight.getName() + "”已停用，请联系客服");
            }
            byte chargeType = freight.getChargeType() == null ? 0 : freight.getChargeType();

            BigDecimal firstFee = nvl(freight.getFirstFee());
            BigDecimal continueFee = nvl(freight.getContinueFee());
            BigDecimal firstWeight = freight.getFirstWeight();
            BigDecimal continueWeight = freight.getContinueWeight();
            if (firstWeight == null || firstWeight.compareTo(BigDecimal.ZERO) <= 0) {
                throw new FreightException("运费模板“" + freight.getName() + "”配置异常：首重必须大于0");
            }
            if (continueWeight == null || continueWeight.compareTo(BigDecimal.ZERO) <= 0) {
                throw new FreightException("运费模板“" + freight.getName() + "”配置异常：续重必须大于0");
            }

            BigDecimal totalWeight = BigDecimal.ZERO;
            int totalQuantity = 0;
            for (FreightCalcItem item : entry.getValue()) {
                BigDecimal weight = item.getWeight() != null && item.getWeight().compareTo(BigDecimal.ZERO) > 0
                        ? item.getWeight() : BigDecimal.ZERO;
                totalWeight = totalWeight.add(weight.multiply(BigDecimal.valueOf(item.getQuantity())));
                totalQuantity += item.getQuantity();
            }

            // 地区规则：优先匹配城市级规则，其次省级规则
            FreightRegion regionRule = matchRegionRule(regionRules, freightId, province, city);
            if (regionRule != null && regionRule.getDeliverable() != null && regionRule.getDeliverable() == 0) {
                throw new FreightException("当前收货地区暂不支持配送");
            }
            BigDecimal regionFirstAdd = regionRule == null ? BigDecimal.ZERO : nvl(regionRule.getFirstFeeAdd());
            BigDecimal regionContinueAdd = regionRule == null ? BigDecimal.ZERO : nvl(regionRule.getContinueFeeAdd());

            int continueUnits;
            if (chargeType == 1) {
                BigDecimal extra = BigDecimal.valueOf(totalQuantity).subtract(firstWeight);
                continueUnits = extra.compareTo(BigDecimal.ZERO) <= 0
                        ? 0 : extra.divide(continueWeight, 0, RoundingMode.CEILING).intValue();
            } else {
                BigDecimal extra = totalWeight.subtract(firstWeight);
                continueUnits = extra.compareTo(BigDecimal.ZERO) <= 0
                        ? 0 : extra.divide(continueWeight, 0, RoundingMode.CEILING).intValue();
            }

            BigDecimal first = firstFee.add(regionFirstAdd);
            BigDecimal cont = continueFee.add(regionContinueAdd);
            BigDecimal regionAddFee = regionFirstAdd.add(regionContinueAdd.multiply(BigDecimal.valueOf(continueUnits)));
            BigDecimal amount = first.add(cont.multiply(BigDecimal.valueOf(continueUnits)))
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal threshold = regionRule != null && regionRule.getFreeThreshold() != null
                    ? regionRule.getFreeThreshold() : freight.getFreeThreshold();
            boolean freeByAmount = threshold != null && totalGoods.compareTo(threshold) >= 0;
            boolean freeByQuantity = freight.getFreeQuantity() != null && freight.getFreeQuantity() > 0
                    && totalQuantity >= freight.getFreeQuantity();
            boolean freeShipping = freeByAmount || freeByQuantity || amount.compareTo(BigDecimal.ZERO) == 0;
            if (freeShipping) {
                amount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            } else {
                allFree = false;
                if (threshold != null) {
                    BigDecimal gap = threshold.subtract(totalGoods);
                    if (gap.compareTo(BigDecimal.ZERO) > 0 && (nextFreeGap == null || gap.compareTo(nextFreeGap) < 0)) {
                        nextFreeGap = gap.setScale(2, RoundingMode.HALF_UP);
                    }
                }
            }

            FreightCalcResult.FreightItemDetail detail = new FreightCalcResult.FreightItemDetail();
            detail.setFreightId(freightId);
            detail.setTemplateName(freight.getName());
            detail.setWeight(totalWeight.setScale(2, RoundingMode.HALF_UP));
            detail.setQuantity(totalQuantity);
            detail.setFirstFee(first.setScale(2, RoundingMode.HALF_UP));
            detail.setContinueFee(cont.setScale(2, RoundingMode.HALF_UP));
            detail.setContinueUnits(continueUnits);
            detail.setRegionAddFee(regionAddFee.setScale(2, RoundingMode.HALF_UP));
            detail.setAmount(amount);
            detail.setFreeShipping(freeShipping);
            detail.setFreeThreshold(threshold);
            detail.setFreeQuantity(freight.getFreeQuantity());
            detail.setChargeType(chargeType);
            result.getItems().add(detail);

            totalAmount = totalAmount.add(amount);
        }

        result.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        result.setFreeShipping(allFree);
        result.setNextFreeThreshold(nextFreeGap);
        return result;
    }

    private FreightRegion matchRegionRule(List<FreightRegion> rules, Long freightId, String province, String city) {
        if (CollUtil.isEmpty(rules) || StrUtil.isBlank(province)) {
            return null;
        }
        String p = province.trim();
        String c = StrUtil.trimToNull(city);
        FreightRegion cityRule = null;
        FreightRegion provinceRule = null;
        for (FreightRegion rule : rules) {
            if (!freightId.equals(rule.getFreightId()) || StrUtil.isBlank(rule.getProvince())) {
                continue;
            }
            if (!p.equals(rule.getProvince().trim())) {
                continue;
            }
            if (StrUtil.isNotBlank(rule.getCity())) {
                if (c != null && c.equals(rule.getCity().trim())) {
                    cityRule = rule;
                }
            } else if (provinceRule == null) {
                provinceRule = rule;
            }
        }
        return cityRule != null ? cityRule : provinceRule;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
