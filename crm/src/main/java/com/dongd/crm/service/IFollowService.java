package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.Follow;

/**
 * <p>
 * 关注表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IFollowService extends IService<Follow> {

    Result<Void> follow(Long userId);
}
