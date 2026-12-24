package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.crm.MemberDetailDto;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.Member;
import com.dongd.crm.pojo.vo.MemberBasicVo;
import com.dongd.crm.pojo.vo.MemberDetailVo;
import com.dongd.crm.pojo.vo.MemberUnreadVo;
import com.dongd.crm.pojo.vo.MemberVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 会员表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
public interface IMemberService extends IService<Member> {

    Result<Void> updateDetail(MemberDetailDto memberDetailDto);

    List<MemberVo> pageFollow(Long current, Long userId);

    List<MemberVo> pageFans(Long current, Long userId);

    MemberDetailVo getDetail();

    MemberBasicVo getBasic();

    MemberUnreadVo getUnread();

    Result<String> uploadAvatar(MultipartFile file) throws Exception;
}
