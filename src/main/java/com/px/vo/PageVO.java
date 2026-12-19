package com.px.vo;

import com.px.dto.PageQueryDTO;
import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 通用分页返回结果。
 *
 * @param <T> 列表元素类型
 */
@Data
public class PageVO<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前页数据 */
    private List<T> list;

    /** 总记录数 */
    private Long total;

    /** 当前页码 */
    private Integer pageNum;

    /** 每页条数 */
    private Integer pageSize;

    /** 总页数 */
    private Integer pages;

    /**
     * 构造分页结果。
     *
     * @param list  当前页数据
     * @param total 总记录数
     * @param query 查询条件（提供 pageNum / pageSize）
     * @param <T>   元素类型
     * @return 分页结果
     */
    public static <T> PageVO<T> of(List<T> list, long total, PageQueryDTO query) {
        PageQueryDTO condition = (query == null) ? new PageQueryDTO() : query;
        return of(list, total, condition.resolvePageNum(), condition.resolvePageSize());
    }

    /**
     * 构造分页结果。
     *
     * @param list     当前页数据
     * @param total    总记录数
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @param <T>      元素类型
     * @return 分页结果
     */
    public static <T> PageVO<T> of(List<T> list, long total, int pageNum, int pageSize) {
        PageVO<T> page = new PageVO<>();
        page.setList(list == null ? Collections.emptyList() : list);
        page.setTotal(total);
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setPages(pageSize <= 0 ? 0 : (int) ((total + pageSize - 1) / pageSize));
        return page;
    }


}
