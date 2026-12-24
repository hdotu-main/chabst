package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.pms.CategoryBasicDto;
import com.dongd.common.pojo.dto.pms.CategoryDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.Category;
import com.dongd.pms.pojo.qo.CategoryQo;
import com.dongd.pms.pojo.vo.CategoryVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 商品分类 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface ICategoryService extends IService<Category> {

    List<CategoryVo> listTree();

    List<CategoryVo> listLevelOne();

    List<CategoryVo> listLevelTwo(Long id);

    List<CategoryVo> listLevelThree(Long parentId);

    PageResult<Category> pageItem(CategoryQo categoryQo);

    Result<Void> deleteBatch(List<Long> ids);

    Result<Void> modifyById(CategoryDto categoryDto);

    Result<Void> add(CategoryDto categoryDto);

    Result<Void> updateBatchNavigation(List<Long> ids);

    Result<Void> updateBatchStatus(List<Long> ids);

    String uploadIcon(MultipartFile file);

    Result<Void> removeIcon(String icon);

    List<CategoryBasicDto> listBasicByIds(List<Long> ids);

    CategoryVo getOneTreeByLevelOneId(Long oneId);

    List<CategoryBasicDto> listBySubjectId(Long subjectId);

    List<CategoryVo> listByBrandId(Long brandId);
}
