// 表单“填入示例”使用的预设数据，便于快速测试，无需逐个字段手填
export const presets = {
  category: {
    parentId: 0,
    name: '测试分类',
    productUnit: '件',
    navigationStatus: 1,
    status: 1
  },
  brand: {
    name: '测试品牌',
    brandStory: '这是一个用于后台测试的预设品牌',
    logo: 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg',
    status: 1,
    categoryIds: [1]
  },
  subject: {
    title: '测试专题',
    picture: 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg',
    description: '用于测试的预设专题描述'
  },
  attribute: {
    name: '测试属性',
    type: 1,
    searchType: 0,
    selectType: 1,
    selectValue: '红色;蓝色;黑色',
    attributeGroupIds: [1],
    categoryIds: [1]
  },
  product: {
    productSn: 'TEST-SN-001',
    categoryId: 1,
    brandId: 1,
    freightId: 1,
    cover: 'https://fastly.jsdelivr.net/npm/@vant/assets/apple-1.jpeg',
    name: '测试商品',
    subTitle: '预设测试商品副标题',
    description: '用于后台测试的预设商品',
    status: 1,
    newStatus: 1,
    recommendStatus: 1,
    previewStatus: 0,
    price: 99.9,
    originalPrice: 129.9,
    giftPoint: 10,
    pointsUseLimit: 1,
    unit: '件',
    weight: 0.5,
    serviceValue: '1;3',
    promotionLimit: 0,
    promotionType: 0,
    showPhotoList: ['https://fastly.jsdelivr.net/npm/@vant/assets/apple-1.jpeg'],
    detailPhotoList: ['https://fastly.jsdelivr.net/npm/@vant/assets/apple-1.jpeg'],
    attributeValueDTOList: [{ attributeId: 1, attributeName: '颜色', attributeValue: '红色' }],
    skuStockDTOList: [
      { skuCode: 'TEST-SKU-001', price: 99.9, stock: 100, lowStock: 10, picture: 'https://fastly.jsdelivr.net/npm/@vant/assets/apple-1.jpeg', saleValue: '默认规格' }
    ]
  },
  freight: {
    name: '测试运费模板',
    chargeType: 1,
    firstWeight: 1,
    firstFee: 6,
    continueWeight: 1,
    continueFee: 2,
    freeThreshold: 99,
    freeQuantity: 2,
    status: 1,
    isDefault: 0
  },
  origin: {
    address: '测试发货地址',
    defaultDeliveryStatus: 0,
    defaultReceiveStatus: 0,
    handlerName: '测试联系人',
    handlerPhone: '13800138000',
    province: '浙江省',
    city: '杭州市',
    region: '西湖区',
    detail: '测试路88号'
  },
  coupon: {
    name: '测试满减券',
    type: 0,
    count: 100,
    amount: 10,
    collectLimit: 1,
    useScope: 0,
    useThreshold: 50,
    publishedCount: 0,
    collectTime: '2026-01-01T00:00:00',
    beginTime: '2026-01-01T00:00:00',
    endTime: '2026-12-31T23:59:59'
  },
  flashPromotion: {
    title: '测试秒杀活动',
    status: 1,
    startDate: '2026-01-01',
    endDate: '2026-12-31'
  },
  flashSession: {
    name: '测试场次',
    status: 1,
    startTime: '2026-01-01T08:00:00',
    endTime: '2026-01-01T10:00:00'
  },
  points: {
    deductionPerAmount: 100,
    maxPercentPerOrder: 30,
    useUnit: 100,
    couponOverlay: 1
  }
}
