create table public.cart
(
    id             serial
        primary key,
    member_id      integer        not null,
    sku_id         integer        not null,
    sku_code       varchar(50)    not null,
    product_id     integer        not null,
    product_sn     varchar(50)    not null,
    product_name   varchar(255)   not null,
    specs          text           not null,
    quantity       integer        default 1 not null,
    amount         numeric(10, 2) not null,
    cover          text           not null,
    create_time    timestamp      default CURRENT_TIMESTAMP not null,
    freight_amount numeric        default 0,
    constraint cart_member_id_sku_id_key
        unique (member_id, sku_id)
);
comment on table public.cart is '购物车';
comment on column public.cart.id is '主键id';
comment on column public.cart.member_id is '会员id';
comment on column public.cart.sku_id is '商品sku id';
comment on column public.cart.sku_code is '商品sku编号';
comment on column public.cart.product_id is '商品id';
comment on column public.cart.product_sn is '商品编号';
comment on column public.cart.product_name is '商品名称';
comment on column public.cart.specs is '商品属性';
comment on column public.cart.quantity is '商品数量';
comment on column public.cart.amount is '商品价格';
comment on column public.cart.cover is '商品图片';
comment on column public.cart.create_time is '创建时间';
comment on column public.cart.freight_amount is '运费';
create index idx_c_member_create
    on public.cart (member_id, create_time);

create table public.freight
(
    id              serial
        primary key,
    name            varchar(50)    not null
        unique,
    charge_type     smallint       default 0 not null,
    first_weight    numeric(10, 2) default 0 not null,
    first_fee       numeric(10, 2) default 0 not null,
    continue_weight numeric(10, 2) default 0 not null,
    continue_fee    numeric(10, 2) default 0 not null,
    free_threshold  numeric(10, 2),
    free_quantity   integer,
    status          smallint       default 1 not null,
    is_default      smallint       default 0 not null
);
comment on table public.freight is '运费模版';
comment on column public.freight.id is '主键id';
comment on column public.freight.name is '模版名称';
comment on column public.freight.charge_type is '计费方式：0-按重量 1-按件数';
comment on column public.freight.first_weight is '首重（按件计费时为首件数量）';
comment on column public.freight.first_fee is '首费';
comment on column public.freight.continue_weight is '续重（按件计费时为续件数量）';
comment on column public.freight.continue_fee is '续费';
comment on column public.freight.free_threshold is '满额包邮门槛，null表示不启用';
comment on column public.freight.free_quantity is '满件包邮数量，null表示不启用';
comment on column public.freight.status is '状态：0-停用 1-启用';
comment on column public.freight.is_default is '是否默认模板：0-否 1-是';

create table public.freight_region
(
    id               serial
        primary key,
    freight_id       integer        not null,
    province         varchar(50)    not null,
    city             varchar(50),
    first_fee_add    numeric(10, 2) default 0 not null,
    continue_fee_add numeric(10, 2) default 0 not null,
    deliverable      smallint       default 1 not null,
    free_threshold   numeric(10, 2)
);
comment on table public.freight_region is '运费模板地区规则';
comment on column public.freight_region.id is '主键id';
comment on column public.freight_region.freight_id is '运费模板id';
comment on column public.freight_region.province is '省份';
comment on column public.freight_region.city is '城市，为空表示全省';
comment on column public.freight_region.first_fee_add is '首费加价';
comment on column public.freight_region.continue_fee_add is '续费加价';
comment on column public.freight_region.deliverable is '是否可配送：0-不可配送 1-可配送';
comment on column public.freight_region.free_threshold is '地区独立满额包邮门槛';
create index idx_freight_region_freight_id
    on public.freight_region (freight_id);
create index idx_freight_region_province_city
    on public.freight_region (province, city);

create table public."order"
(
    id                      serial
        primary key,
    order_sn                varchar(255)   not null
        unique,
    member_id               integer        not null,
    member_name             varchar(50)    not null,
    coupon_id               integer,
    total_amount            numeric(10, 2) default 0 not null,
    pay_amount              numeric(10, 2) default 0 not null,
    freight_amount          numeric(10, 2) default 0 not null,
    freight_detail          text,
    point_amount            numeric(10, 2) default 0 not null,
    coupon_amount           numeric(10, 2) default 0 not null,
    pay_type                smallint       default 0 not null,
    order_type              smallint       default 0 not null,
    status                  smallint       default 0 not null,
    confirm_status          smallint       default 0 not null,
    delivery_company        varchar(64),
    delivery_sn             varchar(255),
    used_points             integer        default 0 not null,
    points_receive          integer        default 0 not null,
    receiver_name           varchar(50)    not null,
    receiver_phone          varchar(11)    not null,
    receiver_post_code      varchar(6),
    receiver_province       varchar(50),
    receiver_city           varchar(50),
    receiver_region         varchar(50),
    receiver_detail_address text,
    bill_type               smallint       default 0 not null,
    bill_header             text,
    bill_content            text,
    bill_receiver_phone     varchar(11),
    auto_confirm_day        integer        default 15 not null,
    pay_time                timestamp,
    delivery_time           timestamp,
    receive_time            timestamp,
    create_time             timestamp      default CURRENT_TIMESTAMP not null,
    update_time             timestamp,
    refund_status           smallint       default 0,
    trade_no                varchar(64)
);
comment on table public."order" is '订单';
comment on column public."order".id is '主键id';
comment on column public."order".order_sn is '订单编号';
comment on column public."order".member_id is '会员id';
comment on column public."order".member_name is '会员名称';
comment on column public."order".coupon_id is '优惠券id';
comment on column public."order".total_amount is '订单总额';
comment on column public."order".pay_amount is '实付总额';
comment on column public."order".freight_amount is '运费金额';
comment on column public."order".freight_detail is '运费计算明细快照（JSON）';
comment on column public."order".point_amount is '积分抵扣金额';
comment on column public."order".coupon_amount is '优惠券抵扣金额';
comment on column public."order".pay_type is '支付方式【0->未支付 1->支付宝 2->微信】';
comment on column public."order".order_type is '订单类型【0->正常订单 1->秒杀订单】';
comment on column public."order".status is '订单状态【0->待付款 1->待发货 2->已发货 3->已完成 4->已关闭 5->无效订单】';
comment on column public."order".confirm_status is '确认收货状态【0->未确认 1->已确认】';
comment on column public."order".delivery_company is '物流公司(配送方式)';
comment on column public."order".delivery_sn is '物流单号';
comment on column public."order".used_points is '下单时使用的积分';
comment on column public."order".points_receive is '可以获得的积分';
comment on column public."order".receiver_name is '收货人姓名';
comment on column public."order".receiver_phone is '收货人电话';
comment on column public."order".receiver_post_code is '收货人邮编';
comment on column public."order".receiver_province is '省份/直辖市';
comment on column public."order".receiver_city is '城市';
comment on column public."order".receiver_region is '区';
comment on column public."order".receiver_detail_address is '详细地址';
comment on column public."order".bill_type is '发票类型【0->不开发票 1->电子发票 2->纸质发票】';
comment on column public."order".bill_header is '发票抬头';
comment on column public."order".bill_content is '发票内容';
comment on column public."order".bill_receiver_phone is '收票人电话';
comment on column public."order".auto_confirm_day is '自动确认时间（天）';
comment on column public."order".pay_time is '支付时间';
comment on column public."order".delivery_time is '发货时间';
comment on column public."order".receive_time is '确认收货时间';
comment on column public."order".create_time is '创建时间';
comment on column public."order".update_time is '更新时间';
comment on column public."order".trade_no is '支付渠道交易号';
create index idx_member_create_status
    on public."order" (member_id, create_time, status);
create index idx_member_status_create
    on public."order" (member_id, status, create_time);

create table public.order_item
(
    id           serial
        primary key,
    order_id     integer        not null,
    order_sn     varchar(255)   not null,
    sku_id       integer,
    sku_code     varchar(50)    not null,
    product_id   integer        not null,
    product_sn   varchar(50)    not null,
    product_name varchar(255),
    specs        text,
    amount       numeric(10, 2) not null,
    quantity     integer        default 1 not null,
    cover        text
);
comment on table public.order_item is '订单内所含商品';
comment on column public.order_item.id is '主键id';
comment on column public.order_item.order_id is '订单id';
comment on column public.order_item.order_sn is '订单编号';
comment on column public.order_item.sku_id is '商品sku_id';
comment on column public.order_item.sku_code is '商品sku编号';
comment on column public.order_item.product_id is '商品id';
comment on column public.order_item.product_sn is '商品编号';
comment on column public.order_item.product_name is '商品名称';
comment on column public.order_item.specs is '商品销售属性';
comment on column public.order_item.amount is '商品价格';
comment on column public.order_item.quantity is '商品数量';
comment on column public.order_item.cover is '商品图片';
create index idx_order_id
    on public.order_item (order_id);

create table public.order_delivery
(
    id               serial
        primary key,
    order_id         integer      not null,
    order_sn         varchar(255) not null,
    delivery_company varchar(64)  not null,
    delivery_sn      varchar(255) not null,
    delivery_time    timestamp    default CURRENT_TIMESTAMP not null,
    operator_id      integer,
    create_time      timestamp    default CURRENT_TIMESTAMP not null
);
comment on table public.order_delivery is '订单发货记录';
comment on column public.order_delivery.id is '主键id';
comment on column public.order_delivery.order_id is '订单id';
comment on column public.order_delivery.order_sn is '订单编号';
comment on column public.order_delivery.delivery_company is '物流公司';
comment on column public.order_delivery.delivery_sn is '物流单号';
comment on column public.order_delivery.delivery_time is '发货时间';
comment on column public.order_delivery.operator_id is '操作人id';
comment on column public.order_delivery.create_time is '创建时间';
create index idx_order_delivery_order_id
    on public.order_delivery (order_id);

create table public.order_return
(
    id                 serial
        primary key,
    order_id           integer        not null,
    order_sn           varchar(255)   not null,
    origin_id          integer        default 0 not null,
    member_id          integer        not null,
    member_name        varchar(50)    not null,
    returner_name      varchar(50)    not null,
    returner_phone     varchar(11)    not null,
    return_amount      numeric(10, 2) not null,
    product_id         integer        not null,
    product_name       varchar(255),
    specs              text,
    product_price      numeric(10, 2) not null,
    product_real_price numeric(10, 2) not null,
    product_count      integer        default 1 not null,
    cover              text,
    reason             varchar(100),
    description        text,
    receiver_name      varchar(50),
    receive_note       text,
    status             smallint       default 0 not null,
    handler_id         integer,
    handler_name       varchar(50),
    handle_note        text,
    receive_time       timestamp,
    handle_time        timestamp,
    create_time        timestamp      default CURRENT_TIMESTAMP not null,
    refund_id          varchar(64),
    refund_time        timestamp
);
comment on table public.order_return is '订单退货';
comment on column public.order_return.id is '主键id';
comment on column public.order_return.order_id is '订单id';
comment on column public.order_return.order_sn is '订单编号';
comment on column public.order_return.origin_id is '收获地址id 默认为0';
comment on column public.order_return.member_id is '会员id';
comment on column public.order_return.member_name is '会员名称';
comment on column public.order_return.returner_name is '退货人姓名';
comment on column public.order_return.returner_phone is '退货人电话';
comment on column public.order_return.return_amount is '退货金额';
comment on column public.order_return.product_id is '商品id';
comment on column public.order_return.product_name is '商品名称';
comment on column public.order_return.specs is '商品属性';
comment on column public.order_return.product_price is '商品价格';
comment on column public.order_return.product_real_price is '商品实际价格';
comment on column public.order_return.product_count is '商品数量';
comment on column public.order_return.cover is '商品图片';
comment on column public.order_return.reason is '退货原因';
comment on column public.order_return.description is '描述';
comment on column public.order_return.receiver_name is '收货人姓名';
comment on column public.order_return.receive_note is '收货人备注';
comment on column public.order_return.status is '申请状态【0->待处理 1->退货中 2->已完成 3->已拒绝】';
comment on column public.order_return.handler_id is '处理人id';
comment on column public.order_return.handler_name is '处理人名称';
comment on column public.order_return.handle_note is '处理备注';
comment on column public.order_return.receive_time is '收货时间';
comment on column public.order_return.handle_time is '处理时间';
comment on column public.order_return.create_time is '创建时间';
create index idx_member_create_time
    on public.order_return (member_id, create_time);
create unique index order_return_member_id_order_id_idx
    on public.order_return (member_id, order_id);

create table public.origin
(
    id                      serial
        primary key,
    address                 text        not null
        unique,
    default_delivery_status smallint    default 0 not null,
    default_receive_status  smallint    default 0 not null,
    handler_name            varchar(50) not null,
    handler_phone           varchar(11) not null,
    province                varchar(50) not null,
    city                    varchar(50) not null,
    region                  varchar(50) not null,
    detail                  text        not null
);
comment on table public.origin is '发货地址';
comment on column public.origin.id is '主键id';
comment on column public.origin.address is '地址';
comment on column public.origin.default_delivery_status is '默认发货地址';
comment on column public.origin.default_receive_status is '默认收货地址';
comment on column public.origin.handler_name is '联系人';
comment on column public.origin.handler_phone is '手机号码';
comment on column public.origin.province is '省';
comment on column public.origin.city is '市';
comment on column public.origin.region is '区';
comment on column public.origin.detail is '详细地址';
create index idx_o_delivery_receive
    on public.origin (default_delivery_status, default_receive_status);
create index idx_province_city
    on public.origin (province, city);

create table public.proof_picture
(
    id              serial
        primary key,
    order_return_id integer not null,
    url             text    not null
);
comment on table public.proof_picture is '证据图片';
comment on column public.proof_picture.id is '主键id';
comment on column public.proof_picture.order_return_id is '退货订单id';
comment on column public.proof_picture.url is '图片地址';
create index idx_order_return_id
    on public.proof_picture (order_return_id);

create table public.undo_log
(
    id            serial
        constraint pk_undo_log
            primary key,
    branch_id     bigint       not null,
    xid           varchar(100) not null,
    context       varchar(128) not null,
    rollback_info bytea        not null,
    log_status    integer      not null,
    log_created   timestamp    not null,
    log_modified  timestamp    not null,
    constraint ux_undo_log
        unique (xid, branch_id)
);
comment on table public.undo_log is 'Seata AT模式回滚日志表';
comment on column public.undo_log.id is '主键ID';
comment on column public.undo_log.branch_id is '分支事务ID';
comment on column public.undo_log.xid is '全局事务ID';
comment on column public.undo_log.context is '上下文';
comment on column public.undo_log.rollback_info is '回滚信息';
comment on column public.undo_log.log_status is '日志状态：0-正常 1-已回滚';
comment on column public.undo_log.log_created is '创建时间';
comment on column public.undo_log.log_modified is '修改时间';

