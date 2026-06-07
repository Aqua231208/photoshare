package cn.lingnan.photo.vo;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;

/**
 * 统一分页响应 VO
 */
@Data
public class PageResult<T> {
    private long total;
    private long pages;
    private long current;
    private long size;
    private List<T> list;

    public static <T> PageResult<T> of(IPage<?> page, List<T> list) {
        PageResult<T> result = new PageResult<>();
        result.setTotal(page.getTotal());
        result.setPages(page.getPages());
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        result.setList(list);
        return result;
    }

    public static <T> PageResult<T> of(IPage<T> page) {
        return of(page, page.getRecords());
    }
}
