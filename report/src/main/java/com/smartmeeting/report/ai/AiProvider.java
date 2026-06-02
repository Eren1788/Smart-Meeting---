package com.smartmeeting.report.ai;

/**
 * AI供应商抽象接口
 */
public interface AiProvider {

    /**
     * 生成会议摘要
     */
    String generateExtract(String rawContent);
}
