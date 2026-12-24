package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.crm.StrategyDto;
import com.dongd.common.pojo.dto.crm.StrategySearchDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.Strategy;
import com.dongd.crm.pojo.entity.Topic;
import com.dongd.crm.pojo.qo.StrategyTopicQo;
import com.dongd.crm.pojo.vo.StrategyAuditVo;
import com.dongd.crm.pojo.vo.StrategyDetailVo;
import com.dongd.crm.pojo.vo.StrategyHistoryVo;
import com.dongd.crm.pojo.vo.StrategyVo;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 攻略 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IStrategyService extends IService<Strategy> {

    List<StrategyVo> rollPageRecommend(Long lastVideoId);

    List<StrategyVo> rollPageFavorite(LocalDateTime lastTime);

    Result<Map<String, Object>> uploadPicture(MultipartFile file, Long strategyId) throws Exception;

    /**
     * 根据已上传的图片推荐话题（耗时操作，与上传解耦，仅作者本人可调用）
     */
    Result<List<Topic>> recommendTopics(Long pictureId);

    Result<Long> addStrategy();

    Result<Void> removeStrategyById(Long strategyId);

    /**
     * 批量删除当前登录用户自己发布的攻略
     *
     * @param strategyIds 攻略ID列表
     */
    Result<Void> removeStrategyByIds(List<Long> strategyIds);

    Result<Void> publish(Long strategyId);

    List<StrategyVo> rollPageByCategoryId(Long categoryId, Long lastStrategyId);

    void initReceiver();

    List<StrategyVo> rollPageByMemberId(Long memberId, LocalDateTime lastCreateTime);

    /**
     * 滚动分页查询当前登录用户发布的攻略
     *
     * @param sortType       排序方式：time-按时间，like-按点赞
     * @param lastCreateTime 上一页最后一条的创建时间
     * @param lastLikeCount  上一页最后一条的点赞数
     * @param lastId         上一页最后一条的攻略ID
     */
    List<StrategyVo> rollPageMine(String sortType, String order, LocalDateTime lastCreateTime, Long lastLikeCount, Long lastId, Long memberId);

    List<StrategyHistoryVo> rollPageHistory(Long lastTime);

    void clearHistory();

    Result<StrategyDetailVo> getDetail(Long strategyId);

    /**
     * 查询攻略审核状态（仅作者本人可查）
     */
    Result<StrategyAuditVo> getAuditStatus(Long strategyId);

    Result<Void> deletePicture(String url, Long strategyId);

    List<StrategyVo> rollPageByTopicId(StrategyTopicQo strategyTopicQo);

    Result<Void> updateStrategy(StrategyDto strategyDto);

    /**
     * 根据商品ID获取热门攻略封面列表（按热度排序）
     *
     * @param productId 商品ID
     * @return 攻略封面列表，最多9条
     */
    Result<List<String>> getHotStrategyCoversByProductId(Long productId);

    /**
     * 根据商品ID滚动分页查询攻略
     *
     * @param productId 商品ID
     * @param lastStrategyId 最后一条攻略ID
     * @return 攻略列表
     */
    List<StrategyVo> rollPageByProductId(Long productId, Long lastStrategyId);

    List<StrategyVo> pageFollow(Long current);

    /**
     * 查询所有攻略（含封面），供搜索服务导入 ES
     */
    List<StrategySearchDto> listAllSearchDto();

    /**
     * 查询单个攻略（含封面），供搜索服务同步到 ES
     */
    StrategySearchDto getOneSearchDto(Long id);

    /**
     * 后台分页查询攻略（支持标题关键词与状态筛选）
     */
    PageResult<Strategy> adminPage(Long current, Long size, String keyword, Integer status);

    /**
     * 后台人工审核攻略
     *
     * @param strategyId      攻略ID
     * @param status          状态 0:通过 1:违规 2:审核中 3:编辑中
     * @param violationReason 违规原因 0:标题违规 1:封面/图片违规 2:正文违规
     */
    Result<Void> adminAudit(Long strategyId, Integer status, Integer violationReason);

    /**
     * 后台批量删除攻略（不校验作者归属）
     */
    Result<Void> adminRemoveByIds(List<Long> strategyIds);
}
