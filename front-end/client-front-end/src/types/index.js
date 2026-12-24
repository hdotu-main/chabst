/**
 * 类型定义
 * 由于使用JS，这里用JSDoc描述类型结构供参考
 */

/**
 * @typedef {Object} Result
 * @property {string} code - 响应状态码，"200"表示成功
 * @property {string} message - 响应消息
 * @property {T} data - 响应数据
 * @template T
 */

/**
 * @typedef {Object} PageResult
 * @property {Array} records - 数据列表
 * @property {number} total - 总记录数
 * @property {number} current - 当前页
 * @property {number} size - 每页数量
 */

// ==================== 用户/会员相关 ====================

/**
 * @typedef {Object} MemberBasicVo - memberApi.getBasic() 返回
 * @property {number} id - 用户ID
 * @property {string} nickname - 昵称
 * @property {string} avatar - 头像
 * @property {number} status - 状态
 * @property {number} likeCount - 点赞数
 * @property {number} followCount - 关注数
 * @property {number} fanCount - 粉丝数
 * @property {number} strategyCount - 攻略数
 * @property {number} points - 积分
 */

/**
 * @typedef {Object} MemberUnreadVo - memberApi.getUnread() 返回
 * @property {number} unreadNotice - 未读通知
 * @property {number} unreadChat - 未读聊天
 * @property {number} unreadCommentReply - 未读评论回复
 * @property {number} unreadDiscussion - 未读商品讨论
 * @property {number} unreadSum - 未读总数
 */

/**
 * @typedef {Object} MemberDetailVo - memberApi.getDetail() 返回
 * @property {number} id - 用户ID
 * @property {string} username - 用户名
 * @property {string} phone - 手机号
 * @property {string} nickname - 昵称
 * @property {string} avatar - 头像
 * @property {number} gender - 性别
 * @property {string} birthday - 生日
 * @property {string} job - 职业
 * @property {string} description - 简介
 * @property {string} province - 省份
 * @property {number} status - 状态
 * @property {string} createTime - 创建时间
 * @property {number} likeCount - 点赞数
 * @property {number} followCount - 关注数
 * @property {number} fanCount - 粉丝数
 * @property {number} strategyCount - 攻略数
 */

/**
 * @typedef {Object} LoginInfoDto
 * @property {string} username - 用户名或手机号
 * @property {string} password - 密码
 * @property {string} captcha - 图形验证码
 * @property {string} secret - 验证码密钥
 */

/**
 * @typedef {Object} CodeDto
 * @property {string} phone - 手机号
 * @property {string} secret - 鉴权密钥
 * @property {string} captcha - 图形验证码
 */

/**
 * @typedef {Object} RegisterDto
 * @property {string} username - 用户名
 * @property {string} phone - 手机号
 * @property {string} password - 密码
 * @property {string} code - 短信验证码
 */

/**
 * @typedef {Object} CaptchaVo
 * @property {string} secret - 验证码密钥
 * @property {string} image - base64图片
 */

/**
 * @typedef {Object} MemberAddressDto - 用户地址
 * @property {number} id - 地址ID
 * @property {number} userId - 用户ID
 * @property {string} userName - 收货人
 * @property {string} phone - 手机号
 * @property {string} postCode - 邮编
 * @property {string} province - 省份
 * @property {string} city - 城市
 * @property {string} region - 区县
 * @property {string} detailAddress - 详细地址
 * @property {number} defaultStatus - 是否默认
 */

// ==================== 商品相关 ====================

/**
 * @typedef {Object} ProductVo
 * @property {number} id - 商品ID
 * @property {string} productSn - 商品编号
 * @property {number} categoryId - 分类ID
 * @property {number} brandId - 品牌ID
 * @property {string} cover - 封面图
 * @property {string} name - 商品名称
 * @property {string} subTitle - 副标题
 * @property {number} price - 价格
 * @property {number} originalPrice - 原价
 * @property {number} promotionPrice - 促销价
 * @property {number} status - 状态 0-下架 1-上架
 * @property {number} newStatus - 新品状态
 * @property {number} recommendStatus - 推荐状态
 * @property {Array<string>} showImages - 展示图片
 * @property {Array<string>} detailImages - 详情图片
 */

/**
 * @typedef {Object} ProductDto
 * @property {number} id - 商品ID
 * @property {string} name - 商品名称
 * @property {string} description - 商品描述
 * @property {Array<string>} showPhotoList - 展示图片
 * @property {Array<string>} detailPhotoList - 详情图片
 * @property {Array<AttributeValueDto>} attributeValueDTOList - 属性值
 * @property {Array<SkuStockDto>} skuStockDTOList - SKU库存
 * @property {Array<FullReductionDto>} fullReductionDTOList - 满减规则
 * @property {Array<LadderDto>} ladderDTOList - 阶梯价格
 */

/**
 * @typedef {Object} CategoryVo
 * @property {number} id - 分类ID
 * @property {string} name - 分类名称
 * @property {number} level - 级别 1-一级 2-二级 3-三级
 * @property {number} parentId - 父级ID
 * @property {string} icon - 图标
 * @property {Array<CategoryVo>} children - 子分类
 */

/**
 * @typedef {Object} BrandVo
 * @property {number} id - 品牌ID
 * @property {string} name - 品牌名称
 * @property {string} logo - 品牌Logo
 */

/**
 * @typedef {Object} SkuStockDto
 * @property {number} id - SKU ID
 * @property {number} productId - 商品ID
 * @property {string} specs - 规格JSON
 * @property {number} stock - 库存
 * @property {number} price - 价格
 */

/**
 * @typedef {Object} AttributeValueDto
 * @property {number} attributeId - 属性ID
 * @property {string} attributeName - 属性名称
 * @property {string} value - 属性值
 */

/**
 * @typedef {Object} FullReductionDto
 * @property {number} fullAmount - 满减金额
 * @property {number} reductionAmount - 减免金额
 */

/**
 * @typedef {Object} LadderDto
 * @property {number} count - 数量
 * @property {number} discount - 折扣
 * @property {number} price - 价格
 */

// ==================== 购物车相关 ====================

/**
 * @typedef {Object} CartVo
 * @property {number} id - 购物车ID
 * @property {number} productId - 商品ID
 * @property {number} skuId - SKU ID
 * @property {string} specs - 规格
 * @property {number} quantity - 数量
 * @property {ProductVo} product - 商品信息
 * @property {SkuStockDto} skuStock - SKU信息
 */

/**
 * @typedef {Object} CartDto
 * @property {number} productId - 商品ID
 * @property {number} skuId - SKU ID
 * @property {string} specs - 规格
 * @property {number} quantity - 数量
 */

// ==================== 订单相关 ====================

/**
 * @typedef {Object} OrderDetail
 * @property {number} id - 订单ID
 * @property {string} orderSn - 订单编号
 * @property {number} totalAmount - 总金额
 * @property {number} payAmount - 实付金额
 * @property {number} status - 订单状态 0-待付款 1-待发货 2-待收货 3-已完成 4-已关闭 5-售后中
 * @property {MemberAddressDto} address - 收货地址
 * @property {Array<OrderItem>} orderItemList - 订单项
 * @property {string} createTime - 创建时间
 */

/**
 * @typedef {Object} OrderItem
 * @property {number} id - 订单项ID
 * @property {number} productId - 商品ID
 * @property {string} productName - 商品名称
 * @property {string} productCover - 商品封面
 * @property {string} specs - 规格
 * @property {number} price - 价格
 * @property {number} quantity - 数量
 */

/**
 * @typedef {Object} OrderDto
 * @property {number} userAddressId - 收货地址ID
 * @property {number} couponId - 优惠券ID
 * @property {number} useIntegration - 使用积分
 * @property {Array<number>} cartIds - 购物车ID列表
 * @property {number} skuId - SKU ID
 * @property {string} specs - 规格
 * @property {number} quantity - 数量
 */

/**
 * @typedef {Object} ConfirmOrderVo
 * @property {MemberAddressDto} address - 收货地址
 * @property {Array<CartVo>} cartItems - 购物车商品
 * @property {number} totalAmount - 总金额
 * @property {number} freight - 运费
 * @property {number} discountAmount - 优惠金额
 * @property {number} payAmount - 应付金额
 * @property {Array<MemberAddressDto>} memberAddressDTOList - 用户地址列表
 * @property {Array<CouponDto>} couponDTOList - 可用优惠券列表
 */

// ==================== 优惠券相关 ====================

/**
 * @typedef {Object} CouponDto
 * @property {number} id - 优惠券ID
 * @property {string} name - 优惠券名称
 * @property {number} amount - 金额
 * @property {number} minAmount - 最小使用金额
 * @property {string} startTime - 开始时间
 * @property {string} endTime - 结束时间
 */

export default {}
