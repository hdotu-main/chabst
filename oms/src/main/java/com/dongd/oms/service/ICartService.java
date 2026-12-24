package com.dongd.oms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.oms.CartDto;
import com.dongd.common.util.Result;
import com.dongd.oms.pojo.entity.Cart;
import com.dongd.oms.pojo.vo.CartVo;

import java.util.List;

/**
 * <p>
 * 购物车 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface ICartService extends IService<Cart> {

    Result<List<CartVo>> listByMemberId();

    Result<Void> add(CartDto cartDto);

    Result<Void> updateQuantity(Long cartId, Integer quantity);

    Result<Void> updateSpecs(CartDto cartDto);

    /**
     * 购物车数据变更后失效缓存（存在事务时在提交后递增版本号）
     *
     * @param memberId 会员id
     */
    void evictCache(Long memberId);
}
