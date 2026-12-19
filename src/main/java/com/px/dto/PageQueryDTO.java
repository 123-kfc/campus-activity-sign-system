package com.px.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 分页查询基础参数，所有列表查询 DTO 继承本类。
 */
@Data
public class PageQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 默认页码 */
    public static final int DEFAULT_PAGE_NUM = 1;
    /** 默认每页条数 */
    public static final int DEFAULT_PAGE_SIZE = 10;
    /** 每页最大条数，防止一次查询过多数据 */
    public static final int MAX_PAGE_SIZE = 200;

    /** 页码，从 1 开始 */
    private Integer pageNum = DEFAULT_PAGE_NUM;

    /** 每页条数 */
    private Integer pageSize = DEFAULT_PAGE_SIZE;

    /**
     * 计算 SQL LIMIT 的偏移量（offset = (pageNum - 1) * pageSize）。
     *
     * @return 偏移量
     */
    public int getOffset() {
        return (resolvePageNum() - 1) * resolvePageSize();
    }

    /**
     * 校正后的页码，最小为 1。
     *
     * @return 页码
     */
    public int resolvePageNum() {
        return (pageNum == null || pageNum < 1) ? DEFAULT_PAGE_NUM : pageNum;
    }

    /**
     * 校正后的每页条数，限定在 [1, MAX_PAGE_SIZE] 区间内。
     *
     * @return 每页条数
     */
    public int resolvePageSize() {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }
}
