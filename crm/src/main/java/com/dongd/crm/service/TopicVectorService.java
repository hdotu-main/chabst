package com.dongd.crm.service;

import java.util.List;
import java.util.Map;

public interface TopicVectorService {

    void syncToVector();

    void clearVector();

    List<Map<String, Object>> search(String query);
}
