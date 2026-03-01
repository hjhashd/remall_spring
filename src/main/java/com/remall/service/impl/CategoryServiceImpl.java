package com.remall.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.entity.Category;
import com.remall.mapper.CategoryMapper;
import com.remall.service.CategoryService;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {
    @Override
    public List<Category> listAll() {
        return this.lambdaQuery()
                .eq(Category::getStatus, 0)
                .orderByAsc(Category::getSortOrder)
                .list();
    }
}
