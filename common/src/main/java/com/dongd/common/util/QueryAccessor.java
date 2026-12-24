package com.dongd.common.util;

import cn.hutool.core.util.StrUtil;
import com.dongd.common.pojo.qo.BaseQo;
import com.dongd.common.pojo.qo.BaseRollQo;

public class QueryAccessor {

    public static <T extends BaseQo> void access(T QueryObject) {
        if (QueryObject.getCurrent() == null || QueryObject.getCurrent() < 1)
            QueryObject.setCurrent(1L);
        if (QueryObject.getSize() == null || QueryObject.getSize() < 1)
            QueryObject.setSize(10L);
        if (StrUtil.isEmpty(QueryObject.getOrder()))
            QueryObject.setOrder("id");
        QueryObject.setSort(QueryObject.getAscStatus() == null || !QueryObject.getAscStatus() ? "desc" : "asc");
        QueryObject.setLast("order by " + QueryObject.getOrder() + " " + QueryObject.getSort());
    }

    public static <T extends BaseRollQo> void access(T QueryObject) {
        if (QueryObject.getSize() == null || QueryObject.getSize() < 1)
            QueryObject.setSize(10L);
        if (StrUtil.isEmpty(QueryObject.getOrder()))
            QueryObject.setOrder("id");
        QueryObject.setSort(QueryObject.getAscStatus() == null || !QueryObject.getAscStatus() ? "desc" : "asc");
        String last = "order by " + QueryObject.getOrder() + " " + QueryObject.getSort() + ", id " + QueryObject.getSort() + " limit " + QueryObject.getSize();
        QueryObject.setApply(getCursor(QueryObject));
        QueryObject.setLast(last);
    }

    private static <T extends BaseRollQo> String getCursor(T QueryObject) {
        if (QueryObject.getLastValue() == null || QueryObject.getLastId() == null) {
            return "true";
        }

        if (QueryObject.getAscStatus() != null && QueryObject.getAscStatus()) {
            return "(" + QueryObject.getOrder() + " > " + QueryObject.getLastValue() + " or (" + QueryObject.getOrder() + " = " + QueryObject.getLastValue() + " and id > " + QueryObject.getLastId() + "))";
        } else {
            return "(" + QueryObject.getOrder() + " < " + QueryObject.getLastValue() + " or (" + QueryObject.getOrder() + " = " + QueryObject.getLastValue() + " and id < " + QueryObject.getLastId() + "))";
        }
    }
}