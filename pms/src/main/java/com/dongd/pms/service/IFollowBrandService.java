package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.FollowBrand;

/**
 * <p>
 * 品牌关注表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2026-02-01
 */
public interface IFollowBrandService extends IService<FollowBrand> {

    /**
     * 关注品牌
     *
     * @param brandId 品牌ID
     * @return 结果
     */
    Result<Void> followBrand(Long brandId);

    /**
     * 取消关注品牌
     *
     * @param brandId 品牌ID
     * @return 结果
     */
    Result<Void> unfollowBrand(Long brandId);

    /**
     * 查询用户是否关注了该品牌
     *
     * @param brandId 品牌ID
     * @return 是否关注
     */
    Boolean isFollowing(Long brandId);

    /**
     * 获取用户关注的品牌ID列表
     *
     * @return 品牌ID列表
     */
    java.util.List<Long> getFollowedBrandIds();

    /**
     * 获取用户关注的品牌数量
     *
     * @return 关注数量
     */
    Long getFollowCount();
}
