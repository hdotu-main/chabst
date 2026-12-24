package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.pms.BrandDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.Brand;
import com.dongd.pms.pojo.qo.BrandQo;
import com.dongd.pms.pojo.vo.BrandDetailVo;
import com.dongd.pms.pojo.vo.BrandVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 品牌 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IBrandService extends IService<Brand> {

    List<BrandVo> listByCategoryId(Long categoryOneId);

    PageResult<BrandVo> pageItem(BrandQo brandQo);

    Result<Void> deleteBatchByIds(List<Long> ids);

    Result<Void> add(BrandDto brandDto);

    Result<Void> modifyById(BrandDto brandDto);

    Result<Void> updateBatchStatus(List<Long> ids);

    String uploadLogo(MultipartFile file);

    Result<Void> removeLogo(String icon);

    List<BrandVo> pageByCategoryId(Long categoryId, Long current, Long size);

    /**
     * 根据当前用户滚动分页查询关注的品牌
     *
     * @param lastBrandId 最后一条品牌ID（用于滚动分页）
     * @return 品牌列表
     */
    List<BrandVo> rollPageFollowedBrands(Long lastBrandId);

    BrandDetailVo getBrandDetailById(Long id);
}
