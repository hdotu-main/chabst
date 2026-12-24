package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.pojo.dto.crm.MemberDto;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.common.pojo.dto.pms.ProductReplyDto;
import com.dongd.common.pojo.qo.BaseRollQo;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.QueryAccessor;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.pms.feign.CrmFeignService;
import com.dongd.pms.mapper.ProductReplyMapper;
import com.dongd.pms.pojo.entity.ProductComment;
import com.dongd.pms.pojo.entity.ProductReply;
import com.dongd.pms.pojo.qo.ProductReplyQo;
import com.dongd.pms.service.IProductCommentService;
import com.dongd.pms.service.IProductReplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * <p>
 * 商品评价回复 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class ProductReplyServiceImpl extends ServiceImpl<ProductReplyMapper, ProductReply> implements IProductReplyService {

    private final IProductCommentService productCommentService;
    private final CrmFeignService crmFeignService;
    private final StringRedisTemplate template;

    @Override
    public PageResult<ProductReply> pageItem(ProductReplyQo productReplyQo) {
        QueryAccessor.access(productReplyQo);
        Page<ProductReply> page = lambdaQuery()
                .eq(ProductReply::getProductCommentId, productReplyQo.getProductCommentId())
                .last(productReplyQo.getLast())
                .page(new Page<>(productReplyQo.getCurrent(), productReplyQo.getSize()));

        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    public List<ProductReply> rollPageItem(BaseRollQo baseRollQo, Long productCommentId) {
        QueryAccessor.access(baseRollQo);
        return lambdaQuery()
                .eq(ProductReply::getProductCommentId, productCommentId)
                .apply(baseRollQo.getApply())
                .last(baseRollQo.getLast())
                .list();
    }

    @Override
    public Result<Void> add(ProductReplyDto productReplyDto) {
        ProductReply productReply = BeanUtil.copyProperties(productReplyDto, ProductReply.class);
        ProductComment productComment = productCommentService.getById(productReply.getProductCommentId());
        if (productComment == null) {
            return Result.error("商品评价不存在");
        }
        Long productId = productComment.getProductId();
        productReply.setProductId(productId);
        MemberDto memberDto = crmFeignService.getById(UserHolder.getUserId()).getData();
        if (memberDto == null) {
            return Result.error("用户不存在");
        }
        productReply.setMemberId(UserHolder.getUserId());
        productReply.setMemberName(memberDto.getNickname());
        productReply.setMemberAvatar(memberDto.getAvatar());
        LocalDateTime now = LocalDateTime.now();
        long nowValue = now.toInstant(ZoneOffset.UTC).toEpochMilli();
        productReply.setCreateTime(now);
        save(productReply);
        productCommentService.lambdaUpdate()
                .eq(ProductComment::getId, productComment.getId())
                .setIncrBy(ProductComment::getReplyCount, 1)
                .update();
        template.opsForZSet().add(
                RedisConstant.REPLY + productComment.getMemberId(),
                "5/" + productReply.getId(),
                nowValue
        );
        template.opsForValue().increment(RedisConstant.UNREAD_COMMENT_REPLY + productComment.getMemberId());
        template.opsForValue().increment(RedisConstant.MEMBER_UNREAD_VERSION + productComment.getMemberId());
        return Result.success();
    }

    @Override
    public Result<Void> removeItem(Long id) {
        ProductReply productReply = getById(id);
        if (productReply == null) {
            return Result.error("回复不存在");
        }
        if (!productReply.getMemberId().equals(UserHolder.getUserId())) {
            return Result.error("无权删除该回复");
        }
        ProductComment productComment = productCommentService.getById(productReply.getProductCommentId());
        removeById(id);
        if (productComment != null) {
            productCommentService.lambdaUpdate()
                    .eq(ProductComment::getId, productComment.getId())
                    .setSql("reply_count = GREATEST(reply_count - 1, 0)")
                    .update();
            template.opsForZSet().remove(
                    RedisConstant.REPLY + productComment.getMemberId(),
                    "5/" + productReply.getId()
            );
        }
        return Result.success();
    }

    @Override
    public List<MessageDto> listMessageByIds(List<Long> ids) {
        return baseMapper.listMessageByIds(ids);
    }
}
