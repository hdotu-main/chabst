package com.dongd.pms.task;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.dongd.common.constant.RedisConstant;
import com.dongd.pms.pojo.entity.Subject;
import com.dongd.pms.service.ISubjectService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class SubjectLoadTask {

    private final ISubjectService subjectService;
    private final StringRedisTemplate template;

    @Scheduled(cron = "0 0 9 * * Mon")
    @PostConstruct
    public void loadSubject() {
        String str = template.opsForValue().get(RedisConstant.SUBJECT);
        long subjectId = 0L;
        if (StrUtil.isNotEmpty(str)) {
            subjectId = JSONUtil.toBean(str, Subject.class).getId();
        }
        List<Long> subjectIds = subjectService.list().stream().map(Subject::getId).collect(Collectors.toList());
        if (CollUtil.isEmpty(subjectIds))
            return;
        if (subjectId != 0L)
            subjectIds.remove(subjectId);
        if (CollUtil.isEmpty(subjectIds))
            return;
        Collections.shuffle(subjectIds);
        subjectService.load(subjectIds.getFirst());
    }
}
