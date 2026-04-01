package com.aetherkb.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 分页响应结果
 *
 * @param <T> 数据类型
 */
@Data
public class PageResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 当前页码
     */
    private Integer page;

    /**
     * 每页大小
     */
    private Integer size;

    /**
     * 总记录数
     */
    private Long total;

    /**
     * 总页数
     */
    private Integer totalPages;

    /**
     * 数据列表
     */
    private List<T> list;

    /**
     * 是否有上一页
     */
    private Boolean hasPrevious;

    /**
     * 是否有下一页
     */
    private Boolean hasNext;

    public PageResponse() {
    }

    public PageResponse(Integer page, Integer size, Long total, List<T> list) {
        this.page = page;
        this.size = size;
        this.total = total;
        this.list = list;
        this.totalPages = (int) Math.ceil((double) total / size);
        this.hasPrevious = page > 1;
        this.hasNext = page < totalPages;
    }

    /**
     * 构建分页响应
     */
    public static <T> PageResponse<T> of(Integer page, Integer size, Long total, List<T> list) {
        return new PageResponse<>(page, size, total, list);
    }
}
