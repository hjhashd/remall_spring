package com.remall.common.result;

import lombok.Data;
import java.util.List;

@Data
public class PageResult<T> {
    private Integer pageNum;
    private Integer pageSize;
    private Integer totalPage;
    private Long total;
    private List<T> list;

    public static <T> PageResult<T> restPage(List<T> list, Integer pageNum, Integer pageSize, Long total) {
        PageResult<T> result = new PageResult<>();
        result.setList(list);
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        result.setTotal(total);
        result.setTotalPage((int) ((total + pageSize - 1) / pageSize));
        return result;
    }
}
