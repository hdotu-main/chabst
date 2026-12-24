package com.dongd.crm.mapper;

import com.dongd.crm.pojo.entity.Member;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.crm.pojo.vo.MemberVo;

import java.util.List;

/**
 * <p>
 * 会员表 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
public interface MemberMapper extends BaseMapper<Member> {

    List<MemberVo> listFollowByIds(List<Long> memberIds, Long memberId);

    List<MemberVo> listFanByIds(List<Long> memberIds, Long memberId);
}
