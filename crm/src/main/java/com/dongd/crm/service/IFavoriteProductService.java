package com.dongd.crm.service;

import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.FavoriteProduct;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IFavoriteProductService extends IService<FavoriteProduct> {

    Result<Void> add(Long id);

    List<Long> listFavoriteProductIds();
}
