package com.dongd.search.service;

import com.dongd.common.util.Result;
import com.dongd.search.pojo.entity.EsMember;
import com.dongd.search.pojo.qo.EsMemberQo;

import java.util.List;

public interface EsMemberService {

    Result<Void> importAll();

    Result<Void> create(Long id);

    Result<Void> removeByIds(List<Long> ids);

    List<EsMember> search(EsMemberQo esMemberQo);

    Result<Void> removeAll();
}
