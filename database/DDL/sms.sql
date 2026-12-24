create table public.coupon
(
    id              serial
        primary key,
    name            varchar(50)    not null
        unique,
    type            smallint       default 0 not null,
    count           integer        default 0 not null,
    amount          numeric(10, 2) default 0 not null,
    collect_limit   integer        default 1 not null,
    use_scope       smallint       default 0 not null,
    use_threshold   numeric(10, 2) default 0 not null,
    published_count integer        default 0 not null,
    collected_count integer        default 0 not null,
    used_count      integer        default 0 not null,
    collect_time    timestamp      default CURRENT_TIMESTAMP not null,
    begin_time      timestamp      default CURRENT_TIMESTAMP not null,
    end_time        timestamp      default CURRENT_TIMESTAMP not null
);
comment on table public.coupon is '优惠券';
comment on column public.coupon.id is '主键id';
comment on column public.coupon.name is '优惠券名称';
comment on column public.coupon.type is '优惠券类型 0-全场赠券 1-会员赠券 2-购物赠券 3-注册赠券';
comment on column public.coupon.count is '优惠券数量';
comment on column public.coupon.amount is '优惠券面额';
comment on column public.coupon.collect_limit is '领取限制';
comment on column public.coupon.use_scope is '使用范围 0-全场 1-指定分类 2-指定商品';
comment on column public.coupon.use_threshold is '使用门槛金额';
comment on column public.coupon.published_count is '已发布数量';
comment on column public.coupon.collected_count is '领取过的数量';
comment on column public.coupon.used_count is '已使用的数量';
comment on column public.coupon.collect_time is '领取时间';
comment on column public.coupon.begin_time is '开始时间';
comment on column public.coupon.end_time is '结束时间';
create index idx_begin_end_type_scope_name
    on public.coupon (begin_time, end_time, type, use_scope, name);
create index idx_type_use_scope_name
    on public.coupon (type, use_scope, name);

create table public.coupon_category_relation
(
    id                   serial
        primary key,
    coupon_id            integer     not null,
    category_id          integer     not null,
    category_name        varchar(50),
    parent_category_name varchar(50),
    constraint coupon_category_relation_coupon_id_category_id_key
        unique (coupon_id, category_id)
);
comment on table public.coupon_category_relation is '优惠券和商品分类关系表';
comment on column public.coupon_category_relation.id is '主键id';
comment on column public.coupon_category_relation.coupon_id is '优惠券id';
comment on column public.coupon_category_relation.category_id is '商品分类id';
comment on column public.coupon_category_relation.category_name is '商品分类名称';
comment on column public.coupon_category_relation.parent_category_name is '父分类名称';

create table public.coupon_member_relation
(
    id           serial
        primary key,
    member_id    integer not null,
    coupon_id    integer not null,
    coupon_count integer default 1 not null
);
comment on table public.coupon_member_relation is '优惠券与会员关系';
comment on column public.coupon_member_relation.id is '主键id';
comment on column public.coupon_member_relation.member_id is '会员id';
comment on column public.coupon_member_relation.coupon_id is '优惠券id';
comment on column public.coupon_member_relation.coupon_count is '优惠券数量';
create index idx_member_count
    on public.coupon_member_relation (member_id, coupon_count);
create unique index idx_member_coupon
    on public.coupon_member_relation (member_id, coupon_id);

create table public.coupon_product_relation
(
    id           serial
        primary key,
    coupon_id    integer      not null,
    product_id   integer      not null,
    product_name varchar(255) not null,
    product_sn   varchar(50)  not null,
    constraint coupon_product_relation_coupon_id_product_id_key
        unique (coupon_id, product_id)
);
comment on table public.coupon_product_relation is '优惠券和商品关系表';
comment on column public.coupon_product_relation.id is '主键id';
comment on column public.coupon_product_relation.coupon_id is '优惠券id';
comment on column public.coupon_product_relation.product_id is '商品id';
comment on column public.coupon_product_relation.product_name is '商品名称';
comment on column public.coupon_product_relation.product_sn is '商品编号';

create table public.flash_product_relation
(
    id                         serial
        primary key,
    flash_promotion_id         integer        not null,
    flash_promotion_session_id integer        not null,
    product_id                 integer        not null,
    flash_promotion_price      numeric(10, 2) not null,
    flash_promotion_limit      integer        not null,
    constraint flash_product_relation_flash_promotion_id_flash_promotion_s_key
        unique (flash_promotion_id, flash_promotion_session_id, product_id)
);
comment on table public.flash_product_relation is '秒杀商品关联';
comment on column public.flash_product_relation.id is '主键id';
comment on column public.flash_product_relation.flash_promotion_id is '秒杀活动id';
comment on column public.flash_product_relation.flash_promotion_session_id is '秒杀场次id';
comment on column public.flash_product_relation.product_id is '商品id';
comment on column public.flash_product_relation.flash_promotion_price is '秒杀价格';
comment on column public.flash_product_relation.flash_promotion_limit is '限购数量';

create table public.flash_promotion
(
    id          serial
        primary key,
    title       varchar(255) not null
        unique,
    status      smallint     default 0 not null,
    start_date  date         not null,
    end_date    date         not null,
    create_time timestamp    default CURRENT_TIMESTAMP not null
);
comment on table public.flash_promotion is '秒杀活动表';
comment on column public.flash_promotion.id is '主键id';
comment on column public.flash_promotion.title is '活动标题';
comment on column public.flash_promotion.status is '活动状态 0-禁用 1-启用';
comment on column public.flash_promotion.start_date is '开始日期';
comment on column public.flash_promotion.end_date is '结束日期';
comment on column public.flash_promotion.create_time is '创建时间';
create index idx_create_title
    on public.flash_promotion (create_time, title);
create index idx_status_title_create
    on public.flash_promotion (status, title, create_time);

create table public.flash_promotion_session
(
    id          serial
        primary key,
    name        varchar(50)            not null
        unique,
    status      smallint               default 0 not null,
    start_time  time without time zone not null,
    end_time    time without time zone not null,
    create_time timestamp              default CURRENT_TIMESTAMP not null
);
comment on table public.flash_promotion_session is '秒杀活动场次表';
comment on column public.flash_promotion_session.id is '主键id';
comment on column public.flash_promotion_session.name is '场次名称';
comment on column public.flash_promotion_session.status is '场次状态 0-禁用 1-启用';
comment on column public.flash_promotion_session.start_time is '开始时间';
comment on column public.flash_promotion_session.end_time is '结束时间';
comment on column public.flash_promotion_session.create_time is '创建时间';
create index idx_fps_status_create
    on public.flash_promotion_session (status, create_time);
create index idx_fps_status_start_end
    on public.flash_promotion_session (status, start_time, end_time);

create table public.full_reduction
(
    id           serial
        primary key,
    product_id   integer        not null
        unique,
    full_price   numeric(10, 2) not null,
    reduce_price numeric(10, 2) not null
);
comment on table public.full_reduction is '商品满减';
comment on column public.full_reduction.id is '主键id';
comment on column public.full_reduction.product_id is '商品id';
comment on column public.full_reduction.full_price is '满价格';
comment on column public.full_reduction.reduce_price is '减价格';

create table public.ladder
(
    id            serial
        primary key,
    product_id    integer        not null,
    product_count integer        not null,
    discount      numeric(10, 2) not null,
    price         numeric(10, 2) not null
);
comment on table public.ladder is '商品阶梯价格';
comment on column public.ladder.id is '主键id';
comment on column public.ladder.product_id is '商品id';
comment on column public.ladder.product_count is '满足数量';
comment on column public.ladder.discount is '折扣';
comment on column public.ladder.price is '价格';

create table public.points_setting
(
    id                    serial
        primary key,
    deduction_per_amount  numeric(10, 2) default 100 not null,
    max_percent_per_order numeric(10, 2) default 300 not null,
    use_unit              integer        default 100 not null,
    coupon_overlay        smallint       default 1 not null
);
comment on column public.points_setting.deduction_per_amount is '每一元需要抵扣的积分数量';
comment on column public.points_setting.max_percent_per_order is '每笔订单最高获取的积分数量';
comment on column public.points_setting.use_unit is '使用积分的最小单元';
comment on column public.points_setting.coupon_overlay is '是否可以和优惠券叠加 0-否 1-是';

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

