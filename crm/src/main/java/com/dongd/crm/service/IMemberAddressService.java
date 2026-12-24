package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.crm.MemberAddressDto;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.MemberAddress;

import java.util.List;

/**
 * <p>
 * 会员地址表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
public interface IMemberAddressService extends IService<MemberAddress> {

    Result<Void> add(MemberAddressDto memberAddressDto);

    Result<Void> modify(MemberAddressDto memberAddressDto);

    /**
     * 根据用户ID查询地址列表（带缓存）
     */
    List<MemberAddress> listByUserId(Long userId);
}
