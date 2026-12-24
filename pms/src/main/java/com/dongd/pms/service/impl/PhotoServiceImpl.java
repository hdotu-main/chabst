package com.dongd.pms.service.impl;

import com.dongd.pms.pojo.entity.Photo;
import com.dongd.pms.mapper.PhotoMapper;
import com.dongd.pms.service.IPhotoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 图片 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
public class PhotoServiceImpl extends ServiceImpl<PhotoMapper, Photo> implements IPhotoService {

}
